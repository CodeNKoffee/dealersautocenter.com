package com.dealersauto.inventory.shared.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT-based security configuration.
 *
 * <p>Authorization matrix:</p>
 * <pre>
 *  Path                              Roles
 *  /auth/**                          Public  (token generation – demo only)
 *  /v3/api-docs/**, /swagger-ui/**   Public  (API docs)
 *  /admin/**                         GLOBAL_ADMIN only
 *  /dealers/**, /vehicles/**         Any authenticated user
 * </pre>
 *
 * <p>Method-level security ({@code @PreAuthorize}) is enabled via
 * {@link EnableMethodSecurity} and used on the admin controller as a
 * second layer of defence (defense-in-depth).</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    private static final String[] PUBLIC_PATHS = {
            "/auth/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/health"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .requestMatchers("/admin/**").hasRole("GLOBAL_ADMIN")
                .requestMatchers(HttpMethod.GET,  "/dealers/**", "/vehicles/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/dealers/**", "/vehicles/**").authenticated()
                .requestMatchers(HttpMethod.PATCH,  "/dealers/**", "/vehicles/**").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/dealers/**", "/vehicles/**").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
