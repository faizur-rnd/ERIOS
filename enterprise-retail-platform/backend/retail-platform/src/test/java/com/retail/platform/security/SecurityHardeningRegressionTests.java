package com.retail.platform.security;

import com.retail.platform.auth.RateLimitService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SecurityHardeningRegressionTests {

    @Test
    void blocksSsrfInternalLoopbackMetadataAndUnsafeSchemes() {
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("http://169.254.169.254/latest/meta-data", false))
            .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("http://127.0.0.1:8080/actuator", false))
            .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("http://metadata.google.internal/computeMetadata/v1/", false))
            .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("http://10.0.0.12/internal", false))
            .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("file:///etc/passwd", false))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SecurityValidationUtils.validateSafeExternalUrl("http://hooks.example.com/callback", true))
            .isInstanceOf(IllegalArgumentException.class);

        URI valid = SecurityValidationUtils.validateSafeExternalUrl("https://hooks.example.com/callback", true);
        assertThat(valid.getHost()).isEqualTo("hooks.example.com");
    }

    @Test
    void sanitizesOpenRedirectsToSafeRelativePaths() {
        assertThat(SecurityValidationUtils.sanitizeRelativeRedirect("https://evil.example/phish", "/admin/dashboard"))
            .isEqualTo("/admin/dashboard");
        assertThat(SecurityValidationUtils.sanitizeRelativeRedirect("//evil.example/phish", "/admin/dashboard"))
            .isEqualTo("/admin/dashboard");
        assertThat(SecurityValidationUtils.sanitizeRelativeRedirect("/\\evil.example", "/admin/dashboard"))
            .isEqualTo("/admin/dashboard");
        assertThat(SecurityValidationUtils.sanitizeRelativeRedirect("/admin/analytics?range=30d", "/admin/dashboard"))
            .isEqualTo("/admin/analytics?range=30d");
    }

    @Test
    void rateLimitFilterBlocksTraversalAndNullBytesBeforeController() throws Exception {
        RateLimitService rateLimitService = mock(RateLimitService.class);
        RateLimitFilter filter = new RateLimitFilter(rateLimitService);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stores/../../etc/passwd");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(400);
        verifyNoInteractions(chain);
        verifyNoInteractions(rateLimitService);
    }

    @Test
    void rateLimitFilterEnforcesStrictLimitOnSensitiveAuthRoutes() throws Exception {
        RateLimitService rateLimitService = mock(RateLimitService.class);
        when(rateLimitService.getLimitStatus(anyString(), anyString(), anyInt(), anyInt()))
            .thenReturn(new RateLimitService.RateLimitInfo(10, 9, java.time.Instant.now().plusSeconds(60)));
        RateLimitFilter filter = new RateLimitFilter(rateLimitService);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/reset-password");
        request.setRemoteAddr("198.51.100.42");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(rateLimitService).checkLimit(eq("auth:sensitive"), eq("ip:198.51.100.42"), eq(10), eq(60));
        verify(chain).doFilter(request, response);
    }
}
