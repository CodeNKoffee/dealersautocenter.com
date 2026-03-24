package com.dealersauto.inventory.shared.security;

/**
 * Application-level roles.
 *
 * <p>{@code GLOBAL_ADMIN} – can access cross-tenant admin endpoints
 * (e.g. GET /admin/dealers/countBySubscription) and is <em>not</em>
 * restricted to a single tenant.</p>
 *
 * <p>{@code TENANT_USER} – regular user scoped to the tenant supplied in
 * {@code X-Tenant-Id}; cannot access admin endpoints.</p>
 */
public enum Role {
    TENANT_USER,
    GLOBAL_ADMIN;

    /** Spring Security role prefix convention. */
    public String authority() {
        return "ROLE_" + this.name();
    }
}
