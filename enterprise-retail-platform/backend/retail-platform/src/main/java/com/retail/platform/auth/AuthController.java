package com.retail.platform.auth;

import com.retail.platform.auth.KeycloakService.KeycloakTokenResponse;
import com.retail.platform.auth.KeycloakService.KeycloakUserInfo;
import com.retail.platform.auth.RefreshTokenService.RefreshTokenRotationResult;
import com.retail.platform.common.ApiResponse;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.security.IdentityResolutionService;
import com.retail.platform.stores.StoreContextService;
import com.retail.platform.tenancy.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Authentication and token management endpoints")
public class AuthController {

    private final KeycloakService keycloakService;
    private final NativeAuthService nativeAuthService;
    private final DevAuthService devAuthService;
    private final RefreshTokenService refreshTokenService;
    private final AuthorizationService authorizationService;
    private final UserRepository userRepository;
    private final StoreContextService storeContextService;
    private final IdentityResolutionService identityResolutionService;
    private final RateLimitService rateLimitService;

    @Value("${app.auth.registration.enabled:false}")
    private boolean registrationEnabled;

    @Value("${app.auth.keycloak.enabled:false}")
    private boolean keycloakEnabled;

    @Value("${app.auth.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.auth.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user with Native IAM first, then Keycloak if configured")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        log.info("Login attempt for user: {}", request.getUsername());

        // Try Native IAM first (primary authentication)
        if (nativeAuthService.isEnabled()) {
            Optional<NativeAuthService.NativeAuthResult> nativeResult =
                nativeAuthService.authenticate(request.getUsername(), request.getPassword());
            if (nativeResult.isPresent()) {
                return handleSuccessfulLogin(nativeResult.get().tokenResponse(), nativeResult.get().user(),
                    nativeResult.get().permissions(), request.getDeviceId(), request.getDeviceName(),
                    httpRequest, httpResponse, "NATIVE");
            }
        }

        // Fallback to Keycloak (optional external identity provider when enabled)
        KeycloakTokenResponse tokenResponse = keycloakEnabled
            ? keycloakService.getToken(request.getUsername(), request.getPassword(), request.getTotp())
            : null;
        UserDto user = null;

        if (tokenResponse == null && devAuthService.isEnabled()) {
            Optional<DevAuthService.DevAuthResult> devResult =
                devAuthService.authenticate(request.getUsername(), request.getPassword());
            if (devResult.isPresent()) {
                tokenResponse = devResult.get().tokenResponse();
                user = devResult.get().user();
            }
        }

        if (tokenResponse == null) {
            log.warn("Failed login for user: {}", request.getUsername());
            return ResponseEntity.status(401)
                .body(ApiResponse.error("INVALID_CREDENTIALS", "Invalid username or password"));
        }

        if (user == null) {
            // Get user info from Keycloak
            KeycloakUserInfo userInfo = keycloakService.getUserInfo(tokenResponse.getAccessToken());
            if (userInfo == null) {
                return ResponseEntity.status(401)
                    .body(ApiResponse.error("USERINFO_FAILED", "Failed to retrieve user profile from identity provider"));
            }

            // Sync user to local database
            user = keycloakService.syncUser(userInfo, tokenResponse.getAccessToken());
            if (user == null) {
                return ResponseEntity.status(403)
                    .body(ApiResponse.error("USER_SYNC_FAILED", "User could not be provisioned in local tenant"));
            }
        }

        // Store refresh token
        String deviceId = request.getDeviceId() != null ? request.getDeviceId() : generateDeviceId(httpRequest);
        refreshTokenService.storeRefreshToken(
            user.getId(),
            tokenResponse.getRefreshToken(),
            deviceId,
            request.getDeviceName(),
            getClientIp(httpRequest),
            httpRequest.getHeader("User-Agent"),
            tokenResponse.getRefreshExpiresIn()
        );

        // Set httpOnly cookie for refresh token
        setRefreshTokenCookie(httpResponse, tokenResponse.getRefreshToken(), tokenResponse.getRefreshExpiresIn());

        // Get user permissions with explicit user/tenant context during login exchange
        Set<String> permissions = Set.of();
        UUID selectedStoreId = null;
        try {
            TenantContext.setCurrentUserId(user.getId().toString());
            if (user.getTenantId() != null) {
                TenantContext.setCurrentTenantId(user.getTenantId().toString());
            }
            permissions = authorizationService.resolvePermissions();

            // Auto-select a default store for the user and set it in context
            // This populates app.current_store_id for RLS policies
            List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();
            if (!accessibleStoreIds.isEmpty()) {
                // Prefer user's assigned store (direct assignment)
                Optional<UUID> assignedStoreId = userRepository.getUserStoreAssignments(user.getId()).stream()
                    .filter(accessibleStoreIds::contains)
                    .findFirst();

                selectedStoreId = assignedStoreId.orElse(accessibleStoreIds.get(0));
                TenantContext.setCurrentStoreId(selectedStoreId.toString());
                log.debug("Auto-selected store context for user {}: {}", user.getUsername(), selectedStoreId);
            }
        } catch (Exception e) {
            log.debug("Permissions resolution skipped during login: {}", e.getMessage());
        } finally {
            StoreContextService.clearRequestContext();
            TenantContext.clear();
        }

        // Initialize StoreContextService with the selected store for this session
        storeContextService.getCurrentContext();

        LoginResponse response = LoginResponse.builder()
            .accessToken(tokenResponse.getAccessToken())
            .expiresIn(tokenResponse.getExpiresIn())
            .tokenType(tokenResponse.getTokenType())
            .user(user)
            .permissions(permissions)
            .build();

        log.info("Successful login for user: {} (tenant: {})", user.getUsername(), user.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private ResponseEntity<ApiResponse<LoginResponse>> handleSuccessfulLogin(
            KeycloakTokenResponse tokenResponse, UserDto user, Set<String> permissions,
            String requestedDeviceId, String requestedDeviceName,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse, String authSource) {

        // Store refresh token
        String deviceId = (requestedDeviceId != null && !requestedDeviceId.isBlank())
            ? requestedDeviceId
            : (httpRequest.getHeader("X-Device-ID") != null ? httpRequest.getHeader("X-Device-ID") : generateDeviceId(httpRequest));
        String deviceName = (requestedDeviceName != null && !requestedDeviceName.isBlank())
            ? requestedDeviceName
            : httpRequest.getHeader("X-Device-Name");

        refreshTokenService.storeRefreshToken(
            user.getId(),
            tokenResponse.getRefreshToken(),
            deviceId,
            deviceName,
            getClientIp(httpRequest),
            httpRequest.getHeader("User-Agent"),
            tokenResponse.getRefreshExpiresIn()
        );

        // Set httpOnly cookie for refresh token
        setRefreshTokenCookie(httpResponse, tokenResponse.getRefreshToken(), tokenResponse.getRefreshExpiresIn());

        Set<String> effectivePermissions = permissions != null ? permissions : Set.of();
        try {
            TenantContext.setCurrentUserId(user.getId().toString());
            if (user.getTenantId() != null) {
                TenantContext.setCurrentTenantId(user.getTenantId().toString());
            }
            if (effectivePermissions.isEmpty()) {
                effectivePermissions = authorizationService.resolvePermissions();
            }

            List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();
            user.setAccessibleStoreIds(accessibleStoreIds);
            if (!accessibleStoreIds.isEmpty()) {
                Optional<UUID> assignedStoreId = userRepository.getUserStoreAssignments(user.getId()).stream()
                    .filter(accessibleStoreIds::contains)
                    .findFirst();
                UUID selectedStoreId = assignedStoreId.orElse(accessibleStoreIds.get(0));
                TenantContext.setCurrentStoreId(selectedStoreId.toString());
                log.debug("Auto-selected store context for {} login user {}: {}", authSource, user.getUsername(), selectedStoreId);
            }
            storeContextService.getCurrentContext();
        } catch (Exception e) {
            log.debug("Context initialization skipped during {} login: {}", authSource, e.getMessage());
        } finally {
            StoreContextService.clearRequestContext();
            TenantContext.clear();
        }

        LoginResponse response = LoginResponse.builder()
            .accessToken(tokenResponse.getAccessToken())
            .expiresIn(tokenResponse.getExpiresIn())
            .tokenType(tokenResponse.getTokenType())
            .user(user)
            .permissions(effectivePermissions)
            .build();

        log.info("Successful {} login for user: {} (tenant: {})", authSource, user.getUsername(), user.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Exchange refresh token for new access token (Native IAM first)")
    public ResponseEntity<ApiResponse<RefreshResponse>> refresh(
            @RequestBody(required = false) RefreshRequest refreshRequest,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String refreshToken = extractRefreshToken(httpRequest, refreshRequest);
        if (refreshToken == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("MISSING_REFRESH_TOKEN", "Refresh token not found"));
        }

        // Validate and rotate refresh token
        RefreshTokenRotationResult result = refreshTokenService.rotateRefreshToken(refreshToken);

        if (!result.isSuccess()) {
            log.warn("Refresh token rotation failed: {}", result.getError());
            clearRefreshTokenCookie(httpResponse);
            return ResponseEntity.status(401)
                .body(ApiResponse.error("INVALID_REFRESH_TOKEN", result.getError()));
        }

        // Try Native IAM refresh first
        KeycloakTokenResponse tokenResponse = null;
        UserDto user = null;
        Set<String> permissions = Set.of();

        if (nativeAuthService.isEnabled()) {
            Optional<NativeAuthService.NativeAuthResult> nativeResult =
                nativeAuthService.refreshForUser(result.getUserId());
            if (nativeResult.isPresent()) {
                tokenResponse = nativeResult.get().tokenResponse();
                user = nativeResult.get().user();
                permissions = nativeResult.get().permissions();
            }
        }

        // Fallback to Keycloak refresh only when enabled
        if (tokenResponse == null) {
            if (keycloakEnabled) {
                tokenResponse = keycloakService.refreshToken(refreshToken);
            }
            if (tokenResponse == null && devAuthService.isEnabled()) {
                Optional<DevAuthService.DevAuthResult> devResult =
                    devAuthService.refreshForUser(result.getUserId());
                if (devResult.isPresent()) {
                    tokenResponse = devResult.get().tokenResponse();
                    user = devResult.get().user();
                }
            }
        }

        if (tokenResponse == null) {
            log.warn("Token refresh failed (Native IAM, Keycloak, and Dev auth all failed)");
            refreshTokenService.revokeRefreshToken(result.getNewRefreshToken(), "TOKEN_REFRESH_FAILED");
            clearRefreshTokenCookie(httpResponse);
            return ResponseEntity.status(401)
                .body(ApiResponse.error("TOKEN_REFRESH_FAILED", "Failed to refresh token"));
        }

        // Update stored refresh token
        refreshTokenService.updateRefreshToken(
            result.getUserId(),
            result.getDeviceId(),
            tokenResponse.getRefreshToken(),
            tokenResponse.getRefreshExpiresIn()
        );

        // Set new refresh token cookie
        setRefreshTokenCookie(httpResponse, tokenResponse.getRefreshToken(), tokenResponse.getRefreshExpiresIn());

        if (user == null) {
            // Get updated user info from Keycloak
            KeycloakUserInfo userInfo = keycloakService.getUserInfo(tokenResponse.getAccessToken());
            if (userInfo == null) {
                return ResponseEntity.status(401)
                    .body(ApiResponse.error("USERINFO_FAILED", "Failed to retrieve user profile from identity provider"));
            }
            user = keycloakService.syncUser(userInfo, tokenResponse.getAccessToken());
        }

        // Get permissions with store context
        if (permissions.isEmpty()) {
            try {
                // Set user/tenant context from the user object for permission resolution
                TenantContext.setCurrentUserId(user.getId().toString());
                if (user.getTenantId() != null) {
                    TenantContext.setCurrentTenantId(user.getTenantId().toString());
                }
                permissions = authorizationService.resolvePermissions();

                // Ensure store context is set (persists from login via session)
                if (TenantContext.getCurrentStoreId() == null) {
                    List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();
                    if (!accessibleStoreIds.isEmpty()) {
                        Optional<UUID> assignedStoreId = userRepository.getUserStoreAssignments(user.getId()).stream()
                            .filter(accessibleStoreIds::contains)
                            .findFirst();
                        UUID selectedStoreId = assignedStoreId.orElse(accessibleStoreIds.get(0));
                        TenantContext.setCurrentStoreId(selectedStoreId.toString());
                        log.debug("Auto-selected store context on refresh for user {}: {}", user.getUsername(), selectedStoreId);
                    }
                }

                // Initialize StoreContextService with the selected store for this session
                storeContextService.getCurrentContext();
            } catch (Exception e) {
                log.debug("Permissions resolution skipped during refresh: {}", e.getMessage());
            } finally {
                StoreContextService.clearRequestContext();
                TenantContext.clear();
            }
        }

        RefreshResponse response = RefreshResponse.builder()
            .accessToken(tokenResponse.getAccessToken())
            .expiresIn(tokenResponse.getExpiresIn())
            .tokenType(tokenResponse.getTokenType())
            .user(user)
            .permissions(permissions)
            .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/logout")
    @Operation(summary = "User logout", description = "Revoke refresh token and clear session")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String refreshToken = extractRefreshToken(httpRequest, null);
        if (refreshToken != null) {
            refreshTokenService.revokeRefreshToken(refreshToken, "LOGOUT");
            if (keycloakEnabled) {
                keycloakService.logoutSession(refreshToken);
                keycloakService.revokeToken(refreshToken);
            }
        }

        clearRefreshTokenCookie(httpResponse);

        // Clear store context on logout
        TenantContext.clear();
        StoreContextService.clearRequestContext();

        log.info("User logged out");
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Logout from all devices", description = "Revoke all refresh tokens for current user")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletResponse httpResponse) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId != null) {
            refreshTokenService.revokeAllUserTokens(localUserId, "LOGOUT_ALL");
        }

        clearRefreshTokenCookie(httpResponse);

        // Clear store context on logout all
        TenantContext.clear();
        StoreContextService.clearRequestContext();

        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Get authenticated user profile with permissions")
    public ResponseEntity<ApiResponse<UserDto>> me(
            @AuthenticationPrincipal Jwt jwt) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("UNAUTHORIZED", "Authenticated user could not be resolved"));
        }

        UserDto user = keycloakService.getLocalUser(localUserId);
        if (user == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("USER_NOT_FOUND", "Authenticated user could not be resolved"));
        }

        // Get permissions
        Set<String> permissions = authorizationService.resolvePermissions();
        user.setPermissions(permissions);

        // Get accessible stores
        List<UUID> accessibleStores = authorizationService.getAccessibleStoreIds();
        user.setAccessibleStoreIds(accessibleStores);

        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @GetMapping("/permissions")
    @Operation(summary = "Get current user permissions", description = "Get all permissions for current user")
    public ResponseEntity<ApiResponse<PermissionsResponse>> permissions(
            @AuthenticationPrincipal Jwt jwt) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("UNAUTHORIZED", "User not authenticated"));
        }

        Set<String> permissions = authorizationService.resolvePermissions();
        List<UUID> accessibleStores = authorizationService.getAccessibleStoreIds();

        PermissionsResponse response = PermissionsResponse.builder()
            .permissions(permissions)
            .accessibleStoreIds(accessibleStores)
            .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/sessions")
    @Operation(summary = "Get active sessions", description = "Get all active refresh token sessions for current user")
    public ResponseEntity<ApiResponse<List<SessionDto>>> sessions(
            @AuthenticationPrincipal Jwt jwt) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("UNAUTHORIZED", "User not authenticated"));
        }

        List<SessionDto> sessions = refreshTokenService.getUserSessions(localUserId);
        return ResponseEntity.ok(ApiResponse.success(sessions));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Revoke session", description = "Revoke a specific refresh token session")
    public ResponseEntity<ApiResponse<Void>> revokeSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("UNAUTHORIZED", "User not authenticated"));
        }

        refreshTokenService.revokeSession(localUserId, sessionId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset", description = "Send a password reset email if the account exists")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {

        try {
            rateLimitService.checkLimit("auth:forgot-password", getClientIp(httpRequest), 5, 3600);
        } catch (RateLimitService.RateLimitExceededException e) {
            return ResponseEntity.status(429)
                .body(ApiResponse.error("RATE_LIMITED", "Too many requests"));
        } catch (RateLimitService.RateLimitUnavailableException e) {
            return ResponseEntity.status(503)
                .body(ApiResponse.error("RATE_LIMIT_UNAVAILABLE", "Service temporarily unavailable"));
        }

        // Always return success to avoid account enumeration.
        if (nativeAuthService.isEnabled()) {
            nativeAuthService.createPasswordResetToken(request.getEmail());
        }
        if (keycloakEnabled) {
            keycloakService.findUserIdByEmail(request.getEmail())
                .ifPresent(userId -> keycloakService.sendPasswordResetEmail(userId));
        }

        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password", description = "Complete a Native IAM password reset using a valid reset token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {

        try {
            rateLimitService.checkLimit("auth:reset-password", getClientIp(httpRequest), 10, 3600);
        } catch (RateLimitService.RateLimitExceededException e) {
            return ResponseEntity.status(429)
                .body(ApiResponse.error("RATE_LIMITED", "Too many requests"));
        } catch (RateLimitService.RateLimitUnavailableException e) {
            return ResponseEntity.status(503)
                .body(ApiResponse.error("RATE_LIMIT_UNAVAILABLE", "Service temporarily unavailable"));
        }

        boolean completed = nativeAuthService.resetPasswordWithToken(request.getToken(), request.getNewPassword());
        if (!completed) {
            return ResponseEntity.status(400)
                .body(ApiResponse.error("INVALID_RESET_TOKEN", "Password reset token is invalid or expired"));
        }

        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password", description = "Change the authenticated user's password (Native IAM first)")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {

        UUID localUserId = resolveCanonicalUserId(jwt);
        if (localUserId == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("UNAUTHORIZED", "User not authenticated"));
        }

        // Try Native IAM password change first
        if (nativeAuthService.isEnabled()) {
            if (!nativeAuthService.validatePassword(localUserId, request.getCurrentPassword())) {
                return ResponseEntity.status(400)
                    .body(ApiResponse.error("INVALID_CURRENT_PASSWORD", "Current password is incorrect"));
            }
            if (nativeAuthService.setPassword(localUserId, request.getNewPassword())) {
                refreshTokenService.revokeAllUserTokens(localUserId, "PASSWORD_CHANGED");
                log.info("Password changed for user {} via Native IAM", localUserId);
                return ResponseEntity.ok(ApiResponse.success(null));
            }
        }

        if (!keycloakEnabled) {
            return ResponseEntity.status(400)
                .body(ApiResponse.error("PASSWORD_CHANGE_UNAVAILABLE", "Password change unavailable for current identity provider"));
        }

        // Fallback to Keycloak password change
        UserDto user = keycloakService.getLocalUser(localUserId);
        if (user == null || user.getExternalId() == null) {
            return ResponseEntity.status(401)
                .body(ApiResponse.error("USER_NOT_FOUND", "User could not be resolved"));
        }

        KeycloakTokenResponse verification =
            keycloakService.getToken(user.getUsername(), request.getCurrentPassword(), null);
        if (verification == null) {
            return ResponseEntity.status(400)
                .body(ApiResponse.error("INVALID_CURRENT_PASSWORD", "Current password is incorrect"));
        }

        if (!keycloakService.setUserPassword(user.getExternalId(), request.getNewPassword())) {
            return ResponseEntity.status(502)
                .body(ApiResponse.error("PASSWORD_UPDATE_FAILED", "Unable to update password"));
        }

        refreshTokenService.revokeAllUserTokens(localUserId, "PASSWORD_CHANGED");
        log.info("Password changed for user {} via Keycloak", user.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/register")
    @Operation(summary = "Register account", description = "Self-service registration (disabled by default)")
    public ResponseEntity<ApiResponse<Void>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        if (!registrationEnabled) {
            return ResponseEntity.status(403)
                .body(ApiResponse.error("REGISTRATION_DISABLED", "Self-service registration is disabled"));
        }

        try {
            rateLimitService.checkLimit("auth:register", getClientIp(httpRequest), 5, 3600);
        } catch (RateLimitService.RateLimitExceededException e) {
            return ResponseEntity.status(429)
                .body(ApiResponse.error("RATE_LIMITED", "Too many requests"));
        } catch (RateLimitService.RateLimitUnavailableException e) {
            return ResponseEntity.status(503)
                .body(ApiResponse.error("RATE_LIMIT_UNAVAILABLE", "Registration temporarily unavailable"));
        }

        String username = request.getUsername() != null && !request.getUsername().isBlank()
            ? request.getUsername()
            : request.getEmail();

        if (nativeAuthService.isEnabled()) {
            boolean created = nativeAuthService.registerUser(
                username, request.getEmail(), request.getFirstName(), request.getLastName(), request.getPassword());
            if (!created) {
                return ResponseEntity.status(409)
                    .body(ApiResponse.error("REGISTRATION_FAILED", "Unable to create account"));
            }
            return ResponseEntity.status(201).body(ApiResponse.success(null));
        }

        boolean created = keycloakEnabled && keycloakService.createKeycloakUser(
            username, request.getEmail(), request.getFirstName(), request.getLastName(), request.getPassword());

        if (!created) {
            return ResponseEntity.status(409)
                .body(ApiResponse.error("REGISTRATION_FAILED", "Unable to create account"));
        }

        keycloakService.findUserIdByEmail(request.getEmail())
            .ifPresent(userId -> keycloakService.assignRealmRole(userId, "VIEWER"));

        return ResponseEntity.status(201).body(ApiResponse.success(null));
    }

    // ============================================================================
    // Helper methods
    // ============================================================================

    private String getClientIp(HttpServletRequest request) {
        // Trust forwarded addresses only through an explicitly configured proxy resolver.
        return request.getRemoteAddr();
    }

    private String extractRefreshToken(HttpServletRequest request, RefreshRequest refreshRequest) {
        if (refreshRequest != null && refreshRequest.getRefreshToken() != null && !refreshRequest.getRefreshToken().isBlank()) {
            return refreshRequest.getRefreshToken().trim();
        }
        // Check httpOnly cookie
        if (request.getCookies() != null) {
            for (var cookie : request.getCookies()) {
                if ("refresh_token".equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                    return cookie.getValue();
                }
            }
        }
        // Fallback to Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String token, int expiresIn) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie("refresh_token", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(expiresIn);
        cookie.setAttribute("SameSite", cookieSameSite);
        response.addCookie(cookie);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie("refresh_token", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", cookieSameSite);
        response.addCookie(cookie);
    }

    private String generateDeviceId(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        String ip = getClientIp(request);
        return Integer.toHexString((userAgent + ip).hashCode());
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LoginRequest {
        @jakarta.validation.constraints.NotBlank
        private String username;
        @jakarta.validation.constraints.NotBlank
        private String password;
        private String totp;
        private String deviceId;
        private String deviceName;
    }

    private UUID resolveCanonicalUserId(Jwt jwt) {
        UUID contextUserId = TenantContext.getCurrentUserIdAsUuid();
        if (contextUserId != null) {
            return contextUserId;
        }
        if (jwt == null) {
            return null;
        }
        String subject = jwt.getClaimAsString("sub");
        if (subject == null || subject.isBlank()) {
            return null;
        }
        try {
            return identityResolutionService.resolveActiveUser(subject).userId();
        } catch (IdentityResolutionService.IdentityResolutionException e) {
            log.warn("Identity resolution failed for subject: {}", e.getErrorCode());
            return null;
        }
    }

    @lombok.Data
    public static class RefreshRequest {
        private String refreshToken;
    }

    @lombok.Data
    public static class ForgotPasswordRequest {
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Email
        private String email;
    }

    @lombok.Data
    public static class ResetPasswordRequest {
        @jakarta.validation.constraints.NotBlank
        private String token;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 12, max = 128)
        private String newPassword;
    }

    @lombok.Data
    public static class ChangePasswordRequest {
        @jakarta.validation.constraints.NotBlank
        private String currentPassword;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 12, max = 128)
        private String newPassword;
    }

    @lombok.Data
    public static class RegisterRequest {
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Email
        private String email;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 12, max = 128)
        private String password;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 100)
        private String firstName;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 100)
        private String lastName;

        @jakarta.validation.constraints.Size(max = 100)
        private String username;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LoginResponse {
        private String accessToken;
        private int expiresIn;
        private String tokenType;
        private UserDto user;
        private Set<String> permissions;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RefreshResponse {
        private String accessToken;
        private int expiresIn;
        private String tokenType;
        private UserDto user;
        private Set<String> permissions;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PermissionsResponse {
        private Set<String> permissions;
        private List<UUID> accessibleStoreIds;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserDto {
        private UUID id;
        private String externalId;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String phone;
        private String avatarUrl;
        private String locale;
        private String timezone;
        private String status;
        private UUID tenantId;
        private String tenantCode;
        private String tenantName;
        private List<String> roles;
        private Set<String> permissions;
        private List<UUID> accessibleStoreIds;
        private Instant lastLoginAt;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SessionDto {
        private UUID id;
        private String deviceId;
        private String deviceName;
        private String ipAddress;
        private String userAgent;
        private Instant createdAt;
        private Instant lastUsedAt;
        private Instant expiresAt;
    }
}
