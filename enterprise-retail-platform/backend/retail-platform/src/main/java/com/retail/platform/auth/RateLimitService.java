package com.retail.platform.auth;

import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitService {

    private final RedisTemplate<String, String> redisTemplate;
    private final Map<String, Deque<Long>> localWindows = new ConcurrentHashMap<>();

    @Value("${app.security.rate-limit.in-memory-fallback:false}")
    private boolean inMemoryFallback;

    // Lua script for atomic rate limiting (sliding window ZSET)
    private static final String RATE_LIMIT_SCRIPT = """
        local key = KEYS[1]
        local limit = tonumber(ARGV[1])
        local window = tonumber(ARGV[2])
        local now = tonumber(ARGV[3])

        -- Remove expired entries
        redis.call('ZREMRANGEBYSCORE', key, 0, now - window * 1000)

        -- Count current requests
        local count = redis.call('ZCARD', key)

        if count >= limit then
            return {0, count}
        end

        -- Add current request with collision-resistant member
        redis.call('ZADD', key, now, now .. ':' .. count .. ':' .. math.random(1000000))
        redis.call('EXPIRE', key, window)

        return {1, count + 1}
        """;

    private static final byte[] RATE_LIMIT_SCRIPT_BYTES = RATE_LIMIT_SCRIPT.getBytes(StandardCharsets.UTF_8);
    private static final String RATE_LIMIT_SCRIPT_SHA1 = computeSha1Hex(RATE_LIMIT_SCRIPT_BYTES);

    private static String computeSha1Hex(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(bytes);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }

    private List<Object> executeRateLimitScript(String key, int limit, int windowSeconds, long now) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] limitBytes = String.valueOf(limit).getBytes(StandardCharsets.UTF_8);
        byte[] windowBytes = String.valueOf(windowSeconds).getBytes(StandardCharsets.UTF_8);
        byte[] nowBytes = String.valueOf(now).getBytes(StandardCharsets.UTF_8);

        return redisTemplate.execute((RedisCallback<List<Object>>) connection -> {
            try {
                return connection.scriptingCommands().evalSha(
                    RATE_LIMIT_SCRIPT_SHA1,
                    ReturnType.MULTI,
                    1,
                    keyBytes, limitBytes, windowBytes, nowBytes
                );
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && msg.contains("NOSCRIPT")) {
                    return connection.scriptingCommands().eval(
                        RATE_LIMIT_SCRIPT_BYTES,
                        ReturnType.MULTI,
                        1,
                        keyBytes, limitBytes, windowBytes, nowBytes
                    );
                }
                throw ex;
            }
        });
    }

    /**
     * Check rate limit for a given key
     * @param prefix Rate limit prefix (e.g., "auth:login")
     * @param identifier Unique identifier (e.g., IP address, user ID)
     * @param limit Maximum requests allowed
     * @param windowSeconds Time window in seconds
     * @throws RateLimitExceededException if limit exceeded
     */
    public void checkLimit(String prefix, String identifier, int limit, int windowSeconds) {
        String key = "ratelimit:" + prefix + ":" + identifier;
        long now = Instant.now().toEpochMilli();

        try {
            List<Object> result = executeRateLimitScript(key, limit, windowSeconds, now);

            if (result != null && !result.isEmpty()) {
                Long allowed = (Long) result.get(0);
                Long currentCount = (Long) result.get(1);

                if (allowed == 0) {
                    log.warn("Rate limit exceeded for {} (count: {}/{})", prefix, currentCount, limit);
                    throw new RateLimitExceededException(
                        "Rate limit exceeded. Maximum " + limit + " requests per " + windowSeconds + " seconds.",
                        prefix,
                        identifier,
                        limit,
                        windowSeconds,
                        currentCount
                    );
                }
            }
        } catch (RateLimitExceededException e) {
            throw e;
        } catch (Exception e) {
            if (inMemoryFallback) {
                log.debug("Redis unavailable for rate limiting ({}), using in-memory fallback", prefix);
                checkLocalLimit(key, prefix, identifier, limit, windowSeconds, now);
                return;
            }
            log.error("Rate limit check failed for prefix {}: {}", prefix, e.getMessage());
            if (isSensitiveRoute(prefix)) {
                throw new RateLimitUnavailableException();
            }
        }
    }

    private void checkLocalLimit(String key, String prefix, String identifier, int limit, int windowSeconds, long now) {
        if (localWindows.size() > 10_000) {
            localWindows.entrySet().removeIf(entry -> {
                synchronized (entry.getValue()) {
                    return entry.getValue().isEmpty() || entry.getValue().peekLast() <= now - (windowSeconds * 1000L);
                }
            });
        }
        long cutoff = now - (windowSeconds * 1000L);
        Deque<Long> timestamps = localWindows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                throw new RateLimitExceededException(
                    "Rate limit exceeded. Maximum " + limit + " requests per " + windowSeconds + " seconds.",
                    prefix,
                    identifier,
                    limit,
                    windowSeconds,
                    timestamps.size()
                );
            }
            timestamps.addLast(now);
        }
    }

    private boolean isSensitiveRoute(String prefix) {
        return prefix.startsWith("auth:") || prefix.startsWith("public:write")
            || prefix.startsWith("public:order") || prefix.startsWith("billing:webhook")
            || prefix.startsWith("stores:write") || prefix.startsWith("admin:")
            || prefix.startsWith("platform:");
    }

    public static class RateLimitUnavailableException extends RuntimeException {
        public RateLimitUnavailableException() {
            super("Rate limit service unavailable");
        }
    }

    /**
     * Check rate limit and return remaining requests
     */
    public RateLimitInfo checkLimitInfo(String prefix, String identifier, int limit, int windowSeconds) {
        String key = "ratelimit:" + prefix + ":" + identifier;
        long now = Instant.now().toEpochMilli();

        try {
            List<Object> result = executeRateLimitScript(key, limit, windowSeconds, now);

            if (result != null && !result.isEmpty()) {
                Long allowed = (Long) result.get(0);
                Long currentCount = (Long) result.get(1);

                return RateLimitInfo.builder()
                    .allowed(allowed == 1)
                    .limit(limit)
                    .remaining((int) Math.max(0L, limit - currentCount))
                    .resetTime(Instant.now().plusSeconds(windowSeconds))
                    .build();
            }
        } catch (Exception e) {
            if (inMemoryFallback) {
                return localLimitStatus(key, limit, windowSeconds, true);
            }
            log.error("Rate limit check failed: {}", e.getMessage());
        }

        // Fail open on info queries when non-strict
        return RateLimitInfo.builder()
            .allowed(true)
            .limit(limit)
            .remaining(limit)
            .resetTime(Instant.now().plusSeconds(windowSeconds))
            .build();
    }

    /**
     * Reset rate limit for a key (e.g., after successful authentication)
     */
    public void resetLimit(String prefix, String identifier) {
        String key = "ratelimit:" + prefix + ":" + identifier;
        localWindows.remove(key);
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            if (!inMemoryFallback) {
                log.warn("Failed to reset rate limit key {}: {}", key, e.getMessage());
            }
        }
    }

    /**
     * Get current rate limit status without incrementing
     */
    public RateLimitInfo getLimitStatus(String prefix, String identifier, int limit, int windowSeconds) {
        String key = "ratelimit:" + prefix + ":" + identifier;
        long now = Instant.now().toEpochMilli();

        try {
            Long count = redisTemplate.execute(
                (RedisCallback<Long>) connection -> {
                    connection.zRemRangeByScore(key.getBytes(), 0, now - windowSeconds * 1000L);
                    return connection.zCard(key.getBytes());
                }
            );

            long currentCount = count != null ? count : 0;

            return RateLimitInfo.builder()
                .allowed(currentCount < limit)
                .limit(limit)
                .remaining((int) Math.max(0L, limit - currentCount))
                .resetTime(Instant.now().plusSeconds(windowSeconds))
                .build();
        } catch (Exception e) {
            if (inMemoryFallback) {
                return localLimitStatus(key, limit, windowSeconds, false);
            }
            log.error("Rate limit status check failed: {}", e.getMessage());
            return RateLimitInfo.builder()
                .allowed(true)
                .limit(limit)
                .remaining(limit)
                .resetTime(Instant.now().plusSeconds(windowSeconds))
                .build();
        }
    }

    private RateLimitInfo localLimitStatus(String key, int limit, int windowSeconds, boolean increment) {
        long now = Instant.now().toEpochMilli();
        long cutoff = now - (windowSeconds * 1000L);
        Deque<Long> timestamps = localWindows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            boolean allowed = timestamps.size() < limit;
            if (increment && allowed) {
                timestamps.addLast(now);
            }
            return RateLimitInfo.builder()
                .allowed(allowed)
                .limit(limit)
                .remaining(Math.max(0, limit - timestamps.size()))
                .resetTime(Instant.now().plusSeconds(windowSeconds))
                .build();
        }
    }

    // ============================================================================
    // Exception & DTO
    // ============================================================================

    public static class RateLimitExceededException extends RuntimeException {
        private final String prefix;
        private final String identifier;
        private final int limit;
        private final int windowSeconds;
        private final long currentCount;

        public RateLimitExceededException(String message, String prefix, String identifier,
                                          int limit, int windowSeconds, long currentCount) {
            super(message);
            this.prefix = prefix;
            this.identifier = identifier;
            this.limit = limit;
            this.windowSeconds = windowSeconds;
            this.currentCount = currentCount;
        }

        public String getPrefix() { return prefix; }
        public String getIdentifier() { return identifier; }
        public int getLimit() { return limit; }
        public int getWindowSeconds() { return windowSeconds; }
        public long getCurrentCount() { return currentCount; }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RateLimitInfo {
        private boolean allowed;
        private int limit;
        private int remaining;
        private Instant resetTime;
    }
}
