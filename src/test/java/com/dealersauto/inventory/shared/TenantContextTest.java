package com.dealersauto.inventory.shared;

import com.dealersauto.inventory.shared.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that {@link TenantContext} is thread-safe and that setting
 * a tenant on thread A does not bleed into thread B.
 */
class TenantContextTest {

    @AfterEach
    void cleanup() { TenantContext.clear(); }

    @Test
    @DisplayName("set/get/clear on the same thread works correctly")
    void singleThread_setGetClear() {
        assertThat(TenantContext.getCurrentTenant()).isNull();

        TenantContext.setCurrentTenant("tenant-x");
        assertThat(TenantContext.getCurrentTenant()).isEqualTo("tenant-x");
        assertThat(TenantContext.hasTenant()).isTrue();

        TenantContext.clear();
        assertThat(TenantContext.getCurrentTenant()).isNull();
        assertThat(TenantContext.hasTenant()).isFalse();
    }

    @Test
    @DisplayName("tenant set on thread A is NOT visible on thread B (thread isolation)")
    void multiThread_tenantIsolated() throws InterruptedException, ExecutionException {
        int threads = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<String>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String tenantId = "tenant-" + i;
            futures.add(pool.submit(() -> {
                TenantContext.setCurrentTenant(tenantId);
                // Simulate some work
                Thread.sleep(10);
                return TenantContext.getCurrentTenant();
            }));
        }

        for (int i = 0; i < threads; i++) {
            assertThat(futures.get(i).get()).isEqualTo("tenant-" + i);
        }

        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
    }
}
