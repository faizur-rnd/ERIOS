package com.retail.platform.security;

import com.retail.platform.auth.DevAuthService;
import com.retail.platform.auth.NativeAuthService;
import com.retail.platform.auth.RateLimitService;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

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

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers("/api/auth/login", "/api/auth/refresh",
                    "/api/auth/forgot-password", "/api/auth/register").permitAll()
                .requestMatchers("/api/public/**", "/api/cms/public/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info", "/error").permitAll()

                // Swagger/OpenAPI
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                // Authenticated endpoints
                .requestMatchers("/api/auth/**").authenticated()
                .requestMatchers("/api/stores/**").authenticated()
                .requestMatchers("/api/cms/admin/**").authenticated()
                .requestMatchers("/api/admin/**").hasRole("TENANT_ADMIN")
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
    @ConditionalOnProperty(name = "app.auth.dev-fallback.enabled", havingValue = "true")
    public JwtDecoder devJwtDecoder(DevAuthService devAuthService) {
        return devAuthService.buildJwtDecoder();
    }

    @Bean
    @ConditionalOnProperty(name = "app.auth.native.enabled", havingValue = "true")
    public JwtDecoder nativeJwtDecoder(NativeAuthService nativeAuthService) {
        return nativeAuthService.buildJwtDecoder();
    }

    @Bean
    public RateLimitFilter rateLimitFilter() {
        return new RateLimitFilter(rateLimitService);
    }
}