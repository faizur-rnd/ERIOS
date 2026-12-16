package com.retail.platform.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.retail.platform.auth.AuthController.UserDto;
import com.retail.platform.auth.KeycloakService.KeycloakTokenResponse;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;

    @Value("${app.auth.native.jwt-secret:}")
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

    public record NativeAuthResult(
        KeycloakTokenResponse tokenResponse,
        UserDto user,
        Set<String> permissions
    ) {}
}
