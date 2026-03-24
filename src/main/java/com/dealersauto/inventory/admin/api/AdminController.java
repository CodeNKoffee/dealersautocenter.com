package com.dealersauto.inventory.admin.api;

import com.dealersauto.inventory.dealer.application.DealerService;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import com.dealersauto.inventory.shared.tenant.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Admin endpoints – accessible to {@code GLOBAL_ADMIN} role only.
 *
 * <p><b>Defence-in-depth:</b> access is restricted at two layers:</p>
 * <ol>
 *   <li>{@link com.dealersauto.inventory.shared.security.SecurityConfig} –
 *       URL-level: {@code /admin/**} requires {@code ROLE_GLOBAL_ADMIN}.</li>
 *   <li>{@code @PreAuthorize} on each method – method-level check that
 *       fires even if the URL matcher is misconfigured.</li>
 * </ol>
 *
 * <h3>Count Scope – Global vs Per-Tenant</h3>
 * <p>By default {@code GET /admin/dealers/countBySubscription} returns
 * <em>global counts across all tenants</em> (GLOBAL_ADMIN perspective).</p>
 *
 * <p>If the caller also supplies an {@code X-Tenant-Id} header, the
 * response is scoped to that specific tenant.  This allows a GLOBAL_ADMIN
 * to answer "how many PREMIUM dealers does tenant-42 have?" without
 * switching to a tenant-user token.</p>
 *
 * <pre>
 * # Global count (no tenant header)
 * GET /admin/dealers/countBySubscription
 * → { "BASIC": 120, "PREMIUM": 45 }
 *
 * # Tenant-scoped count (with tenant header)
 * GET /admin/dealers/countBySubscription
 * X-Tenant-Id: tenant-001
 * → { "BASIC": 8, "PREMIUM": 3 }
 * </pre>
 */
@Tag(name = "Admin", description = "Cross-tenant administration – GLOBAL_ADMIN only")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final DealerService dealerService;

    /**
     * Returns dealer counts grouped by subscription type.
     *
     * <p><b>Scope:</b></p>
     * <ul>
     *   <li>No {@code X-Tenant-Id} header → <em>global</em> count across all tenants.</li>
     *   <li>{@code X-Tenant-Id} present → count scoped to that tenant only.</li>
     * </ul>
     */
    @Operation(
        summary = "Count dealers by subscription type",
        description = """
            Returns `{ "BASIC": n, "PREMIUM": n }`.

            **Scope rules:**
            - Without `X-Tenant-Id`: global count across **all** tenants.
            - With `X-Tenant-Id`: count restricted to that tenant only.

            Requires `GLOBAL_ADMIN` role.
            """,
        responses = {
            @ApiResponse(responseCode = "200", description = "Counts returned"),
            @ApiResponse(responseCode = "401", description = "Unauthenticated"),
            @ApiResponse(responseCode = "403", description = "Insufficient role")
        }
    )
    @PreAuthorize("hasRole('GLOBAL_ADMIN')")
    @GetMapping("/dealers/countBySubscription")
    public ResponseEntity<Map<SubscriptionType, Long>> countBySubscription(
            @Parameter(description = "Optional – scope count to a specific tenant")
            @RequestHeader(value = "X-Tenant-Id", required = false) String tenantHeader) {

        String activeTenant = TenantContext.getCurrentTenant();

        Map<SubscriptionType, Long> counts = (activeTenant != null && !activeTenant.isBlank())
                ? dealerService.countBySubscriptionForTenant(activeTenant)
                : dealerService.countBySubscriptionGlobal();

        return ResponseEntity.ok(counts);
    }
}
