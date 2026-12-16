package com.retail.platform.auth;

import com.retail.platform.identity.UserRepository;
import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    // ============================================================================
    // Token Storage
    // ============================================================================

    @Transactional
    public void storeRefreshToken(UUID userId, String refreshToken, String deviceId,
                                   String deviceName, String ipAddress, String userAgent, int expiresIn) {

        // Hash the refresh token for storage (never store plain text)
        String tokenHash = hashToken(refreshToken);

        // Check if token already exists for this device
        Optional<RefreshToken> existing = refreshTokenRepository
            .findByUserIdAndDeviceIdAndRevokedAtIsNull(userId, deviceId);

        if (existing.isPresent()) {
            // Update existing token
            RefreshToken token = existing.get();
            token.setTokenHash(tokenHash);
            token.setExpiresAt(Instant.now().plusSeconds(expiresIn));
            token.setLastUsedAt(Instant.now());
            token.setIpAddress(ipAddress);
            token.setUserAgent(userAgent);
            if (deviceName != null) {
                token.setDeviceName(deviceName);
            }
            refreshTokenRepository.save(token);
        } else {
            // Create new token
            RefreshToken token = new RefreshToken();
            var user = userRepository.findById(userId).orElseThrow();
            token.setUser(user);
            token.setTenantId(user.getTenant().getId());
            token.setTokenHash(tokenHash);
            token.setDeviceId(deviceId);
            token.setDeviceName(deviceName);
            token.setIpAddress(ipAddress);
            token.setUserAgent(userAgent);
            token.setExpiresAt(Instant.now().plusSeconds(expiresIn));
            token.setCreatedAt(Instant.now());
            token.setLastUsedAt(Instant.now());
            refreshTokenRepository.save(token);
        }

        // Enforce max sessions per user (e.g., 10)
        enforceMaxSessions(userId, 10);
    }

    @Transactional
    public RefreshTokenRotationResult rotateRefreshToken(String oldRefreshToken) {
        String oldTokenHash = hashToken(oldRefreshToken);

        Optional<RefreshToken> tokenOpt = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(oldTokenHash);

        if (tokenOpt.isEmpty()) {
            refreshTokenRepository.findByTokenHash(oldTokenHash).ifPresent(reused -> {
                if ("ROTATED".equals(reused.getRevocationReason())) {
                    log.warn("Refresh token replay detected for user {}; revoking all active sessions",
                        reused.getUser().getId());
                    revokeAllUserTokens(reused.getUser().getId(), "TOKEN_REPLAY_DETECTED");
                }
            });
            return RefreshTokenRotationResult.failure("Token not found or already revoked");
        }

        RefreshToken oldToken = tokenOpt.get();

        // Check expiry
        if (oldToken.getExpiresAt().isBefore(Instant.now())) {
            revokeToken(oldToken, "EXPIRED");
            return RefreshTokenRotationResult.failure("Token expired");
        }

        // Check if user is still active
        if (!oldToken.getUser().getStatus().equals("ACTIVE")) {
            revokeToken(oldToken, "USER_INACTIVE");
            return RefreshTokenRotationResult.failure("User account inactive");
        }

        // Generate new refresh token
        String newRefreshToken = generateRefreshToken();
        String newTokenHash = hashToken(newRefreshToken);

        // Revoke old token and flush UPDATE before inserting replacement token
        revokeToken(oldToken, "ROTATED");
        refreshTokenRepository.flush();

        // Create new token
        RefreshToken newToken = new RefreshToken();
        newToken.setUser(oldToken.getUser());
        newToken.setTenantId(oldToken.getTenantId());
        newToken.setTokenHash(newTokenHash);
        newToken.setDeviceId(oldToken.getDeviceId());
        newToken.setDeviceName(oldToken.getDeviceName());
        newToken.setIpAddress(oldToken.getIpAddress());
        newToken.setUserAgent(oldToken.getUserAgent());
        newToken.setExpiresAt(Instant.now().plusSeconds(60 * 60 * 24 * 30)); // 30 days
        newToken.setCreatedAt(Instant.now());
        newToken.setLastUsedAt(Instant.now());
        refreshTokenRepository.save(newToken);

        return RefreshTokenRotationResult.success(
            oldToken.getUser().getId(),
            oldToken.getDeviceId(),
            newRefreshToken
        );
    }

    @Transactional
    public void updateRefreshToken(UUID userId, String deviceId, String newRefreshToken, int expiresIn) {
        String tokenHash = hashToken(newRefreshToken);

        refreshTokenRepository.findByUserIdAndDeviceIdAndRevokedAtIsNull(userId, deviceId)
            .ifPresent(token -> {
                token.setTokenHash(tokenHash);
                token.setExpiresAt(Instant.now().plusSeconds(expiresIn));
                token.setLastUsedAt(Instant.now());
                refreshTokenRepository.save(token);
            });
    }

    @Transactional
    public void revokeRefreshToken(String refreshToken, String reason) {
        String tokenHash = hashToken(refreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash)
            .ifPresent(token -> revokeToken(token, reason));
    }

    @Transactional
    public void revokeSession(UUID userId, UUID sessionId) {
        refreshTokenRepository.findById(sessionId)
            .filter(token -> token.getUser().getId().equals(userId))
            .ifPresent(token -> revokeToken(token, "USER_REVOKED"));
    }

    @Transactional
    public void revokeAllUserTokens(UUID userId, String reason) {
        List<RefreshToken> tokens = refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId);
        for (RefreshToken token : tokens) {
            revokeToken(token, reason);
        }
    }

    private void revokeToken(RefreshToken token, String reason) {
        token.setRevokedAt(Instant.now());
        token.setRevocationReason(reason);
        refreshTokenRepository.save(token);
    }

    // ============================================================================
    // Query Methods
    // ============================================================================

    public List<AuthController.SessionDto> getUserSessions(UUID userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId);

        return tokens.stream()
            .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
            .map(this::mapToSessionDto)
            .collect(Collectors.toList());
    }

    private AuthController.SessionDto mapToSessionDto(RefreshToken token) {
        AuthController.SessionDto dto = new AuthController.SessionDto();
        dto.setId(token.getId());
        dto.setDeviceId(token.getDeviceId());
        dto.setDeviceName(token.getDeviceName());
        dto.setIpAddress(token.getIpAddress());
        dto.setUserAgent(token.getUserAgent());
        dto.setCreatedAt(token.getCreatedAt());
        dto.setLastUsedAt(token.getLastUsedAt());
        dto.setExpiresAt(token.getExpiresAt());
        return dto;
    }

    // ============================================================================
    // Maintenance
    // ============================================================================

    @Scheduled(cron = "0 0 3 * * *") // Daily at 3 AM
    @Transactional
    public void cleanupExpiredTokens() {
        Instant now = Instant.now();

        // Revoke expired tokens
        List<RefreshToken> expiredTokens = refreshTokenRepository.findByExpiresAtBeforeAndRevokedAtIsNull(now);
        for (RefreshToken token : expiredTokens) {
            revokeToken(token, "EXPIRED");
        }

        // Hard delete old revoked tokens (older than 30 days)
        Instant cutoff = now.minusSeconds(60 * 60 * 24 * 30);
        refreshTokenRepository.deleteByRevokedAtBefore(cutoff);

        log.info("Cleaned up {} expired tokens", expiredTokens.size());
    }

    private void enforceMaxSessions(UUID userId, int maxSessions) {
        List<RefreshToken> activeTokens = refreshTokenRepository
            .findByUserIdAndRevokedAtIsNullOrderByLastUsedAtAsc(userId);

        if (activeTokens.size() > maxSessions) {
            int toRevoke = activeTokens.size() - maxSessions;
            for (int i = 0; i < toRevoke; i++) {
                revokeToken(activeTokens.get(i), "MAX_SESSIONS_EXCEEDED");
            }
        }
    }

    // ============================================================================
    // Token Utilities
    // ============================================================================

    private String hashToken(String token) {
        // Use a secure hash (in production, use BCrypt or Argon2)
        // For now, using SHA-256 with a pepper
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            String pepper = "retail-platform-refresh-token-pepper"; // Should be in config
            byte[] hash = digest.digest((token + pepper).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash token", e);
        }
    }

    private String generateRefreshToken() {
        byte[] randomBytes = new byte[32];
        new java.security.SecureRandom().nextBytes(randomBytes);
        return bytesToHex(randomBytes);
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    // ============================================================================
    // Result Classes
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RefreshTokenRotationResult {
        private boolean success;
        private String error;
        private UUID userId;
        private String deviceId;
        private String newRefreshToken;

        public static RefreshTokenRotationResult success(UUID userId, String deviceId, String newRefreshToken) {
            return RefreshTokenRotationResult.builder()
                .success(true)
                .userId(userId)
                .deviceId(deviceId)
                .newRefreshToken(newRefreshToken)
                .build();
        }

        public static RefreshTokenRotationResult failure(String error) {
            return RefreshTokenRotationResult.builder()
                .success(false)
                .error(error)
                .build();
        }
    }

    // ============================================================================
    // Entity & Repository
    // ============================================================================

    @Entity
    @Table(name = "refresh_tokens", indexes = {
        @Index(name = "idx_refresh_tokens_user", columnList = "user_id"),
        @Index(name = "idx_refresh_tokens_device", columnList = "user_id, device_id"),
        @Index(name = "idx_refresh_tokens_token_hash", columnList = "token_hash"),
        @Index(name = "idx_refresh_tokens_expires", columnList = "expires_at"),
        @Index(name = "idx_refresh_tokens_revoked", columnList = "revoked_at")
    })
    @lombok.Getter
    @lombok.Setter
    public static class RefreshToken {

        @Id
        @Column(name = "id", updatable = false, nullable = false)
        private UUID id;

        @Column(name = "tenant_id", nullable = false)
        private UUID tenantId;

        @ManyToOne
        @JoinColumn(name = "user_id", nullable = false)
        private com.retail.platform.identity.User user;

        @Column(name = "token_hash", nullable = false, length = 64, unique = true)
        private String tokenHash;

        @Column(name = "device_id", nullable = false, length = 100)
        private String deviceId;

        @Column(name = "device_name", length = 255)
        private String deviceName;

        @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.INET)
        @Column(name = "ip_address", columnDefinition = "inet")
        private java.net.InetAddress ipAddress;

        public String getIpAddress() {
            return ipAddress != null ? ipAddress.getHostAddress() : null;
        }

        public void setIpAddress(String ip) {
            if (ip == null || ip.isBlank()) {
                this.ipAddress = null;
                return;
            }
            try {
                this.ipAddress = java.net.InetAddress.getByName(ip);
            } catch (java.net.UnknownHostException e) {
                this.ipAddress = null;
            }
        }

        @Column(name = "user_agent", columnDefinition = "TEXT")
        private String userAgent;

        @Column(name = "expires_at", nullable = false)
        private Instant expiresAt;

        @Column(name = "last_used_at")
        private Instant lastUsedAt;

        @Column(name = "revoked_at")
        private Instant revokedAt;

        @Column(name = "revocation_reason", length = 100)
        private String revocationReason;

        @Column(name = "created_at", updatable = false)
        private Instant createdAt;

        @PrePersist
        protected void onCreate() {
            if (id == null) {
                id = UUID.randomUUID();
            }
            if (createdAt == null) {
                createdAt = Instant.now();
            }
        }
    }

    public interface RefreshTokenRepository extends org.springframework.data.jpa.repository.JpaRepository<RefreshToken, UUID> {
        Optional<RefreshToken> findByTokenHash(String tokenHash);
        Optional<RefreshToken> findByTokenHashAndRevokedAtIsNull(String tokenHash);
        Optional<RefreshToken> findByUserIdAndDeviceIdAndRevokedAtIsNull(UUID userId, String deviceId);
        List<RefreshToken> findByUserIdAndRevokedAtIsNull(UUID userId);
        List<RefreshToken> findByUserIdAndRevokedAtIsNullOrderByLastUsedAtAsc(UUID userId);
        List<RefreshToken> findByExpiresAtBeforeAndRevokedAtIsNull(Instant now);
        void deleteByRevokedAtBefore(Instant cutoff);
    }
}