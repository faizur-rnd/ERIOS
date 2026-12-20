package com.retail.platform.security;

import com.nimbusds.jwt.SignedJWT;
import com.retail.platform.auth.DevAuthService;
import com.retail.platform.auth.NativeAuthService;
import com.retail.platform.auth.RateLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.text.ParseException;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;
    private final RateLimitService rateLimitService;
    private final TenantContextFilter tenantContextFilter;
    private final RequestIdFilter requestIdFilter;
    private final DevAuthService devAuthService;
    private final NativeAuthService nativeAuthService;

    @Value("${app.security.cors.allowed-origins}")
    private String[] allowedOrigins;

    @Value("${app.security.cors.allowed-methods}")
    private String[] allowedMethods;

    @Value("${app.security.cors.allowed-headers}")
    private String[] allowedHeaders;

    @Value("${app.security.cors.allow-credentials:true}")
    private boolean allowCredentials;

    @Value("${app.security.cors.max-age:3600}")
    private long maxAge;

    @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:}")
    private String jwkSetUri;

    @Value("${app.auth.keycloak.enabled:false}")
    private boolean keycloakEnabled;

    @Value("${springdoc.swagger-ui.enabled:false}")
    private boolean swaggerUiEnabled;

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean apiDocsEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(headers -> headers
                .httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true)
                    .maxAgeInSeconds(31536000))
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
                .referrerPolicy(referrer -> referrer
                    .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentSecurityPolicy(csp -> csp
                    .policyDirectives("default-src 'self'; frame-ancestors 'none'; base-uri 'self'"))
                .permissionsPolicy(permissions -> permissions
                    .policy("camera=(), microphone=(), geolocation=()"))
            )
            .authorizeHttpRequests(auth -> auth
                // Public auth & storefront/CMS endpoints
                .requestMatchers(
                    "/api/auth/login",
                    "/api/auth/refresh",
                    "/api/auth/forgot-password",
                    "/api/auth/reset-password",
                    "/api/auth/register"
                ).permitAll()
                .requestMatchers("/api/public/**", "/api/cms/public/**").permitAll()
                .requestMatchers("/api/billing/webhooks/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info", "/actuator/prometheus", "/error").permitAll()

                // Swagger/OpenAPI (public only when explicitly enabled, e.g. local profile)
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                    .access((authentication, context) ->
                        new org.springframework.security.authorization.AuthorizationDecision(
                            swaggerUiEnabled || apiDocsEnabled
                        ))

                // Authenticated endpoints
                .requestMatchers("/api/auth/**").authenticated()
                .requestMatchers("/api/stores/**").authenticated()
                .requestMatchers("/api/cms/admin/**").authenticated()
                .requestMatchers("/api/admin/**").hasAnyRole("TENANT_ADMIN", "PLATFORM_SUPER_ADMIN")
                .requestMatchers("/api/platform/**").hasRole("PLATFORM_SUPER_ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
            )
            .addFilterBefore(requestIdFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(tenantContextFilter, BearerTokenAuthenticationFilter.class)
            .addFilterBefore(rateLimitFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(allowedOrigins));
        configuration.setAllowedMethods(Arrays.asList(allowedMethods));
        configuration.setAllowedHeaders(Arrays.asList(allowedHeaders));
        configuration.setAllowCredentials(allowCredentials);
        configuration.setMaxAge(maxAge);
        configuration.setExposedHeaders(List.of("X-Tenant-ID", "X-Request-ID"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    @Primary
    public JwtDecoder jwtDecoder() {
        JwtDecoder nativeDecoder = nativeAuthService.isEnabled() ? nativeAuthService.buildJwtDecoder() : null;
        JwtDecoder devDecoder = devAuthService.isEnabled() ? devAuthService.buildJwtDecoder() : null;
        JwtDecoder keycloakDecoder = (keycloakEnabled && jwkSetUri != null && !jwkSetUri.isBlank())
            ? NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build()
            : null;

        return token -> {
            String issuer = extractUnverifiedIssuer(token);
            if ("retail-platform-native".equals(issuer)) {
                if (nativeDecoder == null) {
                    throw new BadJwtException("Native IAM token issuer is disabled");
                }
                return nativeDecoder.decode(token);
            }
            if ("retail-platform-dev".equals(issuer)) {
                if (devDecoder == null) {
                    throw new BadJwtException("Dev fallback token issuer is disabled");
                }
                return devDecoder.decode(token);
            }
            if (keycloakDecoder != null) {
                return keycloakDecoder.decode(token);
            }
            if (nativeDecoder != null) {
                return nativeDecoder.decode(token);
            }
            if (devDecoder != null) {
                return devDecoder.decode(token);
            }
            throw new BadJwtException("No active JWT decoder available for token issuer");
        };
    }

    private String extractUnverifiedIssuer(String token) {
        try {
            return SignedJWT.parse(token).getJWTClaimsSet().getIssuer();
        } catch (ParseException e) {
            return null;
        }
    }

    @Bean
    public RateLimitFilter rateLimitFilter() {
        return new RateLimitFilter(rateLimitService);
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}