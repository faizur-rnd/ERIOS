package com.retail.platform.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.retail.platform.auth.AuthController.UserDto;
import com.retail.platform.auth.KeycloakService.KeycloakTokenResponse;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.RoleRepository;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.identity.UserRole;
import com.retail.platform.identity.UserRoleRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Native IAM authentication service.
 * This is the primary authentication provider for the platform.
 * Keycloak integration is optional and handled separately via KeycloakService.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NativeAuthService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;
    private final RefreshTokenService refreshTokenService;
    private final JdbcTemplate jdbcTemplate;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.auth.native.jwt-secret:${app.security.jwt.secret:}}")
    private String jwtSecret;

    @Value("${app.auth.native.jwt-expiration-seconds:3600}")
    private int jwtExpirationSeconds;

    @Value("${app.auth.native.refresh-expiration-seconds:604800}")
    private int refreshExpirationSeconds;

    @Value("${app.auth.native.enabled:true}")
    private boolean enabled;

    public boolean isEnabled() {
        return enabled && jwtSecret != null && !jwtSecret.isBlank();
    }

    public JwtDecoder buildJwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(getSecretKey())
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    }

    /**
     * Authenticate user with username/email and password.
     */
    @Transactional
    public Optional<NativeAuthResult> authenticate(String username, String password) {
        if (!isEnabled()) {
            return Optional.empty();
        }

        // Find user by username or email
        User user = userRepository.findByUsername(username)
            .orElseGet(() -> userRepository.findByEmail(username).orElse(null));

        if (user == null) {
            log.debug("Native auth failed: user not found for {}", username);
            return Optional.empty();
        }

        if (!"ACTIVE".equals(user.getStatus())) {
            log.debug("Native auth failed: user {} is not active (status: {})", username, user.getStatus());
            return Optional.empty();
        }

        // Verify password
        if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            log.debug("Native auth failed: invalid password for {}", username);
            return Optional.empty();
        }

        // Update last login
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        log.info("Native authentication successful for user: {}", user.getUsername());
        return Optional.of(issueTokens(user));
    }

    /**
     * Refresh tokens for a user.
     */
    @Transactional(readOnly = true)
    public Optional<NativeAuthResult> refreshForUser(UUID userId) {
        if (!isEnabled()) {
            return Optional.empty();
        }
        return userRepository.findById(userId)
            .filter(u -> "ACTIVE".equals(u.getStatus()))
            .map(this::issueTokens);
    }

    /**
     * Set password for a user.
     */
    @Transactional
    public boolean setPassword(UUID userId, String newPassword) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Password updated for user {}", user.getUsername());
        return true;
    }

    /**
     * Validate current password for a user.
     */
    @Transactional(readOnly = true)
    public boolean validatePassword(UUID userId, String currentPassword) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.getPasswordHash() == null) {
            return false;
        }
        return passwordEncoder.matches(currentPassword, user.getPasswordHash());
    }

    /**
     * Issue a short-lived password reset token for an active Native IAM account.
     */
    @Transactional
    public Optional<String> createPasswordResetToken(String email) {
        if (!isEnabled() || email == null || email.isBlank()) {
            return Optional.empty();
        }

        Optional<User> userOpt = userRepository.findActiveByEmail(email.trim());
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = HexFormat.of().formatHex(randomBytes);
        String tokenHash = sha256Hex(rawToken);
        Instant expiresAt = Instant.now().plus(30, ChronoUnit.MINUTES);

        jdbcTemplate.update(
            "INSERT INTO password_reset_tokens (id, user_id, tenant_id, token_hash, expires_at) VALUES (?, ?, ?, ?, ?)",
            UUID.randomUUID(),
            user.getId(),
            user.getTenant().getId(),
            tokenHash,
            Timestamp.from(expiresAt)
        );

        log.info("Password reset token issued for user {} (tenant={})", user.getId(), user.getTenant().getId());
        return Optional.of(rawToken);
    }

    /**
     * Complete password reset using a previously issued reset token.
     */
    @Transactional
    public boolean resetPasswordWithToken(String rawToken, String newPassword) {
        if (!isEnabled() || rawToken == null || rawToken.isBlank() || newPassword == null || newPassword.isBlank()) {
            return false;
        }

        String tokenHash = sha256Hex(rawToken.trim());
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT id, user_id FROM password_reset_tokens WHERE token_hash = ? AND used_at IS NULL AND expires_at > NOW()",
            tokenHash
        );

        if (rows.isEmpty()) {
            return false;
        }

        UUID tokenId = (UUID) rows.get(0).get("id");
        UUID userId = (UUID) rows.get(0).get("user_id");

        User user = userRepository.findById(userId).orElse(null);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            return false;
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        jdbcTemplate.update("UPDATE password_reset_tokens SET used_at = NOW() WHERE id = ?", tokenId);
        refreshTokenService.revokeAllUserTokens(userId, "PASSWORD_RESET");
        log.info("Password reset completed for user {}", userId);
        return true;
    }

    /**
     * Self-service registration under Native IAM when registration is enabled.
     */
    @Transactional
    public boolean registerUser(String username, String email, String firstName, String lastName, String password) {
        if (!isEnabled()) {
            return false;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String normalizedUsername = (username != null && !username.isBlank()) ? username.trim() : normalizedEmail;

        if (userRepository.findByEmail(normalizedEmail).isPresent()
            || userRepository.findByUsername(normalizedUsername).isPresent()) {
            return false;
        }

        Tenant tenant = tenantRepository.findByCode("default")
            .or(() -> tenantRepository.findAll().stream().findFirst())
            .orElse(null);
        if (tenant == null) {
            return false;
        }

        User user = new User();
        user.setTenant(tenant);
        user.setExternalId("native-" + UUID.randomUUID());
        user.setEmail(normalizedEmail);
        user.setUsername(normalizedUsername);
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setStatus("ACTIVE");
        user.setPasswordHash(passwordEncoder.encode(password));
        user = userRepository.save(user);

        final User savedUser = user;
        roleRepository.findByTenantIdAndCode(tenant.getId(), "VIEWER").ifPresent(viewerRole -> {
            UserRole userRole = new UserRole();
            userRole.setUser(savedUser);
            userRole.setRole(viewerRole);
            userRole.setScopeType(AuthorizationService.ScopeType.TENANT);
            userRole.setActive(true);
            userRole.setAssignmentSource(UserRole.AssignmentSource.SYSTEM);
            userRoleRepository.save(userRole);
        });

        log.info("Registered local Native IAM user {} in tenant {}", savedUser.getUsername(), tenant.getCode());
        return true;
    }

    /**
     * Issue JWT tokens for a user.
     */
    private NativeAuthResult issueTokens(User user) {
        Instant now = Instant.now();
        Tenant tenant = user.getTenant();

        // Build JWT claims
        JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
            .subject(user.getId().toString())
            .issuer("retail-platform-native")
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plusSeconds(jwtExpirationSeconds)))
            .claim("tenant_id", tenant.getId().toString())
            .claim("email", user.getEmail())
            .claim("preferred_username", user.getUsername())
            .claim("external_id", user.getExternalId());

        // Add role information
        List<String> roles = authorizationService.getUserRoleCodes(user.getId());
        claimsBuilder.claim("realm_access", Map.of("roles", roles));
        claimsBuilder.claim("roles", roles);

        // Add permissions
        Set<String> permissions = authorizationService.resolvePermissions(user.getId(), tenant.getId());
        claimsBuilder.claim("permissions", new ArrayList<>(permissions));

        JWTClaimsSet claims = claimsBuilder.build();
        String accessToken = signJwt(claims);

        KeycloakTokenResponse tokenResponse = new KeycloakTokenResponse();
        tokenResponse.setAccessToken(accessToken);
        tokenResponse.setRefreshToken(UUID.randomUUID().toString());
        tokenResponse.setExpiresIn(jwtExpirationSeconds);
        tokenResponse.setRefreshExpiresIn(refreshExpirationSeconds);
        tokenResponse.setTokenType("Bearer");

        UserDto userDto = UserDto.builder()
            .id(user.getId())
            .externalId(user.getExternalId())
            .username(user.getUsername())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .phone(user.getPhone())
            .avatarUrl(user.getAvatarUrl())
            .locale(user.getLocale())
            .timezone(user.getTimezone())
            .status(user.getStatus())
            .tenantId(tenant.getId())
            .tenantCode(tenant.getCode())
            .roles(roles)
            .build();

        return new NativeAuthResult(tokenResponse, userDto, permissions);
    }

    private String signJwt(JWTClaimsSet claims) {
        try {
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(new MACSigner(getSecretKey()));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign native JWT", e);
        }
    }

    private SecretKey getSecretKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            keyBytes = Arrays.copyOf(keyBytes, 32);
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public record NativeAuthResult(
        KeycloakTokenResponse tokenResponse,
        UserDto user,
        Set<String> permissions
    ) {}
}
