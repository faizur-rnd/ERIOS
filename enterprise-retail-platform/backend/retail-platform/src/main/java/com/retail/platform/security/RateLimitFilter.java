package com.retail.platform.security;

import com.retail.platform.auth.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        // Define rate limit rules
        RateLimitRule rule = getRateLimitRule(path, method);
        if (rule != null) {
            String identifier = getClientIdentifier(request);
            try {
                rateLimitService.checkLimit(rule.prefix(), identifier, rule.limit(), rule.windowSeconds());
            } catch (RateLimitService.RateLimitExceededException e) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write(String.format(
                    "{\"error\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"%s\",\"limit\":%d,\"window\":%d}",
                    e.getMessage(), e.getLimit(), e.getWindowSeconds()
                ));
                return;
            } catch (RateLimitService.RateLimitUnavailableException e) {
                response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"RATE_LIMIT_UNAVAILABLE\"}");
                return;
            }

            // Add rate limit headers
            RateLimitService.RateLimitInfo info = rateLimitService.getLimitStatus(
                rule.prefix(), identifier, rule.limit(), rule.windowSeconds());
            response.setHeader("X-RateLimit-Limit", String.valueOf(info.getLimit()));
            response.setHeader("X-RateLimit-Remaining", String.valueOf(info.getRemaining()));
            response.setHeader("X-RateLimit-Reset", String.valueOf(info.getResetTime().getEpochSecond()));
        }

        filterChain.doFilter(request, response);
    }

    private RateLimitRule getRateLimitRule(String path, String method) {
        // Auth endpoints - stricter limits
        if (path.startsWith("/api/auth/login")) {
            return new RateLimitRule("auth:login", 10, 60); // 10 per minute
        }
        if (path.startsWith("/api/auth/refresh")) {
            return new RateLimitRule("auth:refresh", 30, 60); // 30 per minute
        }
        if (path.startsWith("/api/auth/")) {
            return new RateLimitRule("auth:general", 60, 60); // 60 per minute
        }

        // Store endpoints
        if (path.startsWith("/api/stores") && (method.equals("POST") || method.equals("PUT") || method.equals("PATCH") || method.equals("DELETE"))) {
            return new RateLimitRule("stores:write", 30, 60); // 30 writes per minute
        }
        if (path.startsWith("/api/stores")) {
            return new RateLimitRule("stores:read", 120, 60); // 120 reads per minute
        }

        // Admin endpoints
        if (path.startsWith("/api/admin/")) {
            return new RateLimitRule("admin:api", 60, 60); // 60 per minute
        }

        // Platform endpoints
        if (path.startsWith("/api/platform/")) {
            return new RateLimitRule("platform:api", 30, 60); // 30 per minute
        }

        // Default API limit
        if (path.startsWith("/api/")) {
            return new RateLimitRule("api:default", 200, 60); // 200 per minute
        }

        return null;
    }

    private String getClientIdentifier(HttpServletRequest request) {
        // Try to get user ID from security context
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        JwtAuthenticationConverter.JwtPrincipal principal = JwtAuthenticationConverter.extractJwtPrincipal(auth);
        if (principal != null && principal.userId() != null) {
            return "user:" + principal.userId();
        }

        // Fall back to IP address
        // Forwarded headers are intentionally ignored here. Only a separately
        // configured trusted-proxy resolver may interpret them.
        return "ip:" + request.getRemoteAddr();
    }

    private record RateLimitRule(String prefix, int limit, int windowSeconds) {}
}
