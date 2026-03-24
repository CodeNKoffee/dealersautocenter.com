package com.dealersauto.inventory.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Extracts and validates a Bearer JWT from the {@code Authorization} header,
 * then populates the Spring {@link SecurityContextHolder}.
 *
 * <p>Runs <em>once per request</em> (extends {@link OncePerRequestFilter})
 * and does nothing if the header is absent – letting Spring Security's
 * default 401 handling take over for protected endpoints.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest  request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain         filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        if (!jwtService.isTokenValid(token)) {
            log.debug("Invalid or expired JWT presented");
            filterChain.doFilter(request, response);
            return;
        }

        // Only set authentication if not already set (idempotent)
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String subject  = jwtService.extractSubject(token);
            Role   role     = jwtService.extractRole(token);
            String tokenTenantId = jwtService.extractTenantId(token);

            var auth = new UsernamePasswordAuthenticationToken(
                    subject,
                    tokenTenantId,
                    List.of(new SimpleGrantedAuthority(role.authority()))
            );
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
            log.debug("Authenticated user [{}] with role [{}]", subject, role);
        }

        filterChain.doFilter(request, response);
    }
}
