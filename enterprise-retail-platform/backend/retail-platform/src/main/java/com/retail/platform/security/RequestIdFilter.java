package com.retail.platform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Slf4j
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-ID";
    public static final String REQUEST_ID_RESPONSE_HEADER = "X-Request-ID";
    private static final ThreadLocal<String> requestIdHolder = new ThreadLocal<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        requestIdHolder.set(requestId);
        response.setHeader(REQUEST_ID_RESPONSE_HEADER, requestId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            requestIdHolder.remove();
        }
    }

    public static String getCurrentRequestId() {
        return requestIdHolder.get();
    }

    public static void setCurrentRequestId(String requestId) {
        requestIdHolder.set(requestId);
    }

    public static void clear() {
        requestIdHolder.remove();
    }
}