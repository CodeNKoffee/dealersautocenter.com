package com.dealersauto.inventory.shared.tenant;

/**
 * Thread-scoped tenant identifier holder.
 *
 * <p>Populated by {@link TenantInterceptor} at the start of every HTTP request
 * and cleared in {@code afterCompletion} to prevent leaks between pooled threads.</p>
 *
 * <p><b>Design note:</b> We use a plain {@link ThreadLocal} because Spring MVC
 * dispatches each request on a single thread (Tomcat/Jetty worker).  If the app
 * ever moves to virtual threads or reactive stacks this must be replaced with a
 * reactor {@code Context} or Loom {@code ScopedValue}.</p>
 */
public final class TenantContext {

    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {}

    public static void setCurrentTenant(String tenantId) {
        CURRENT_TENANT.set(tenantId);
    }

    public static String getCurrentTenant() {
        return CURRENT_TENANT.get();
    }

    /** Must be called in a finally-block or interceptor afterCompletion. */
    public static void clear() {
        CURRENT_TENANT.remove();
    }

    public static boolean hasTenant() {
        String t = CURRENT_TENANT.get();
        return t != null && !t.isBlank();
    }
}
