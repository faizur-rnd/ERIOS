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
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
 * Local development authentication fallback used when Keycloak is unavailable
 * and {@code app.auth.dev-fallback.enabled=true}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DevAuthService {

    private static final List<String> DEV_ROLES = List.of(
        "CMS_ADMIN",
        "CMS_EDITOR",
        "CMS_REVIEWER",
        "CMS_PUBLISHER",
        "BUSINESS_MANAGER",
        "BRAND_MANAGER",
        "TENANT_ADMIN",
        "PLATFORM_SUPER_ADMIN"
    );

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;

    @Value("${app.auth.dev-fallback.enabled:false}")
    private boolean enabled;

    @Value("${app.auth.dev-fallback.username:admin}")
    private String devUsername;

    @Value("${app.auth.dev-fallback.password:admin}")
    private String devPassword;

    @Value("${app.auth.dev-fallback.jwt-secret:dev-fallback-secret-key-must-be-at-least-32-bytes-long!}")
    private String jwtSecret;

    public boolean isEnabled() {
        return enabled;
    }

    public JwtDecoder buildJwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(getSecretKey())
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    }

    @Transactional
    public Optional<DevAuthResult> authenticate(String username, String password) {
        if (!enabled) {
            return Optional.empty();
        }
        if (!Objects.equals(devUsername, username) || !Objects.equals(devPassword, password)) {
            return Optional.empty();
        }

        Tenant tenant = tenantRepository.findAll().stream()
            .findFirst()
            .orElseGet(this::createDefaultTenant);

        String externalId = "dev-" + devUsername;
        User user = userRepository.findByExternalId(externalId)
            .orElseGet(() -> createDevUser(externalId, tenant));
        user.setLastLoginAt(Instant.now());
        user = userRepository.save(user);

        return Optional.of(issueTokens(user, tenant));
    }

    @Transactional(readOnly = true)
    public Optional<DevAuthResult> refreshForUser(UUID userId) {
        if (!enabled) {
            return Optional.empty();
        }
        return userRepository.findById(userId)
            .map(user -> issueTokens(user, user.getTenant()));
    }

    private DevAuthResult issueTokens(User user, Tenant tenant) {
        int expiresIn = 3600;
        int refreshExpiresIn = 86400;
        Instant now = Instant.now();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .subject(user.getId().toString())
            .issuer("retail-platform-dev")
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plusSeconds(expiresIn)))
            .claim("tenant_id", tenant.getId().toString())
            .claim("email", user.getEmail())
            .claim("preferred_username", user.getUsername())
            .claim("realm_access", Map.of("roles", DEV_ROLES))
            .claim("roles", DEV_ROLES)
            .claim("permissions", List.of("*"))
            .build();

        String accessToken = signJwt(claims);

        KeycloakTokenResponse tokenResponse = new KeycloakTokenResponse();
        tokenResponse.setAccessToken(accessToken);
        tokenResponse.setRefreshToken(UUID.randomUUID().toString());
        tokenResponse.setExpiresIn(expiresIn);
        tokenResponse.setRefreshExpiresIn(refreshExpiresIn);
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
            .roles(DEV_ROLES)
            .build();

        log.warn("Issued DEV fallback token for user '{}'. Do not enable app.auth.dev-fallback.enabled in production.", user.getUsername());
        return new DevAuthResult(tokenResponse, userDto);
    }

    private String signJwt(JWTClaimsSet claims) {
        try {
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(new MACSigner(getSecretKey()));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign dev JWT", e);
        }
    }

    private SecretKey getSecretKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            keyBytes = Arrays.copyOf(keyBytes, 32);
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    private Tenant createDefaultTenant() {
        Tenant tenant = new Tenant();
        tenant.setCode("DEFAULT");
        tenant.setName("Default Tenant");
        tenant.setDisplayName("Default Tenant");
        tenant.setStatus("ACTIVE");
        return tenantRepository.save(tenant);
    }

    private User createDevUser(String externalId, Tenant tenant) {
        User user = new User();
        user.setExternalId(externalId);
        user.setUsername(devUsername);
        user.setEmail(devUsername + "@local.dev");
        user.setFirstName("Dev");
        user.setLastName("Admin");
        user.setStatus("ACTIVE");
        user.setTenant(tenant);
        return userRepository.save(user);
    }

    public record DevAuthResult(KeycloakTokenResponse tokenResponse, UserDto user) {}
}
