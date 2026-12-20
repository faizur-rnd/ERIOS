package com.retail.platform.security;

import com.retail.platform.auth.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if (containsSuspiciousTraversalOrNullByte(path, request.getQueryString())) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"BAD_REQUEST\",\"message\":\"Rejected unsafe request path or query\"}");
            return;
        }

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
                    "{\"error\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Too many requests\",\"limit\":%d,\"window\":%d}",
                    e.getLimit(), e.getWindowSeconds()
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

    private static boolean containsSuspiciousTraversalOrNullByte(String path, String query) {
        String combined = (path != null ? path : "") + "?" + (query != null ? query : "");
        String lower = combined.toLowerCase();
        return lower.contains("../")
            || lower.contains("..\\")
            || lower.contains("%2e%2e")
            || lower.contains("%00")
            || combined.indexOf('\0') >= 0;
    }

    private RateLimitRule getRateLimitRule(String path, String method) {
        // Auth endpoints - stricter limits against brute-force & enumeration
        if (path.startsWith("/api/auth/login")) {
            return new RateLimitRule("auth:login", 10, 60);
        }
        if (path.startsWith("/api/auth/forgot-password")
            || path.startsWith("/api/auth/reset-password")
            || path.startsWith("/api/auth/register")) {
            return new RateLimitRule("auth:sensitive", 10, 60);
        }
        if (path.startsWith("/api/auth/refresh")) {
            return new RateLimitRule("auth:refresh", 30, 60);
        }
        if (path.startsWith("/api/auth/")) {
            return new RateLimitRule("auth:general", 60, 60);
        }

        // Billing webhook ingress
        if (path.startsWith("/api/billing/webhooks/")) {
            return new RateLimitRule("billing:webhook", 120, 60);
        }

        // Public unauthenticated write endpoints (anti-spam / abuse protection)
        if ("POST".equals(method) && path.startsWith("/api/public/storefront/orders")) {
            return new RateLimitRule("public:order", 10, 60);
        }
        if ("POST".equals(method) && (
            path.startsWith("/api/public/inquiries")
            || path.startsWith("/api/public/contact")
            || path.startsWith("/api/public/demo-request")
            || path.startsWith("/api/public/newsletter")
            || path.startsWith("/api/cms/public/careers/")
        )) {
            return new RateLimitRule("public:write", 10, 60);
        }

        // Store endpoints
        if (path.startsWith("/api/stores") && (method.equals("POST") || method.equals("PUT") || method.equals("PATCH") || method.equals("DELETE"))) {
            return new RateLimitRule("stores:write", 30, 60);
        }
        if (path.startsWith("/api/stores")) {
            return new RateLimitRule("stores:read", 120, 60);
        }

        // Feature flags
        if (path.startsWith("/api/feature-flags")) {
            return new RateLimitRule("feature_flags:api", 120, 60);
        }

        // Admin endpoints
        if (path.startsWith("/api/admin/")) {
            return new RateLimitRule("admin:api", 60, 60);
        }

        // Platform endpoints
        if (path.startsWith("/api/platform/")) {
            return new RateLimitRule("platform:api", 30, 60);
        }

        // Default API limit
        if (path.startsWith("/api/")) {
            return new RateLimitRule("api:default", 200, 60);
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
