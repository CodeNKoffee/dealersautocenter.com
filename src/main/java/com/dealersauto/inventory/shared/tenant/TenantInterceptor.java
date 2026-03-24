package com.dealersauto.inventory.shared.tenant;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

/**
 * Intercepts every HTTP request to:
 * <ol>
 *   <li>Extract {@code X-Tenant-Id} header.</li>
 *   <li>Store it in {@link TenantContext} for the duration of the request.</li>
 *   <li>Return {@code 400 Bad Request} when the header is absent on non-admin paths.</li>
 * </ol>
 *
 * <p><b>Admin paths</b> ({@code /admin/**}) are exempt from the mandatory-header rule
 * because {@code GLOBAL_ADMIN} operates cross-tenant.  If a tenant header <em>is</em>
 * present on an admin call it is still stored, enabling optional tenant-scoped admin
 * queries.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantInterceptor implements HandlerInterceptor {

    public static final String TENANT_HEADER = "X-Tenant-Id";

    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws IOException {

        String tenantId = request.getHeader(TENANT_HEADER);
        String path     = request.getRequestURI();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isGlobalAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GLOBAL_ADMIN"));

        // Admin paths do NOT require X-Tenant-Id (GLOBAL_ADMIN is cross-tenant)
        if (isGlobalAdmin || path.startsWith("/admin/")) {
            if (tenantId != null && !tenantId.isBlank()) {
                TenantContext.setCurrentTenant(tenantId.trim());
            }
            return true;
        }

        if (auth != null && auth.getCredentials() instanceof String tokenTenantId) {
            if (tenantId == null || tenantId.isBlank()) {
                log.warn("Request to {} rejected – missing or blank {}", path, TENANT_HEADER);
                writeErrorResponse(response, HttpStatus.BAD_REQUEST,
                        "Missing required header: " + TENANT_HEADER);
                return false;
            }

            if (!tenantId.trim().equals(tokenTenantId)) {
                log.warn("Tenant spoofing attempt: header {} != token {}", tenantId, tokenTenantId);
                writeErrorResponse(response, HttpStatus.FORBIDDEN,
                        "Tenant mismatch. The " + TENANT_HEADER + " does not match the authenticated token.");
                return false;
            }

            TenantContext.setCurrentTenant(tokenTenantId);
            log.debug("Tenant [{}] handling {} {}", tokenTenantId, request.getMethod(), path);
            return true;
        }

        if (tenantId == null || tenantId.isBlank()) {
            log.warn("Request to {} rejected – missing or blank {}", path, TENANT_HEADER);
            writeErrorResponse(response, HttpStatus.BAD_REQUEST,
                    "Missing required header: " + TENANT_HEADER);
            return false;
        }

        TenantContext.setCurrentTenant(tenantId.trim());
        log.debug("Tenant [{}] handling {} {}", tenantId.trim(), request.getMethod(), path);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        TenantContext.clear();
    }

    // ---------------------------------------------------------------
    private void writeErrorResponse(HttpServletResponse response,
                                    HttpStatus status,
                                    String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "status",    status.value(),
                "error",     status.getReasonPhrase(),
                "message",   message,
                "timestamp", Instant.now().toString()
        ));
    }
}
