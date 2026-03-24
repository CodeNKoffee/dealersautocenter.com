package com.dealersauto.inventory.dealer.infrastructure;

import com.dealersauto.inventory.dealer.domain.Dealer;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DealerRepository extends JpaRepository<Dealer, UUID> {

    /** All dealers belonging to the given tenant (paginated). */
    Page<Dealer> findAllByTenantId(String tenantId, Pageable pageable);

    /** Find a single dealer within a specific tenant. */
    Optional<Dealer> findByIdAndTenantId(UUID id, String tenantId);

    /** Existence check used during patch/delete to confirm tenant ownership. */
    boolean existsByIdAndTenantId(UUID id, String tenantId);

    /**
     * Cross-tenant count grouped by subscription type.
     * Used exclusively by GLOBAL_ADMIN — no tenant filter applied.
     *
     * @return list of [SubscriptionType, count] pairs
     */
    @Query("SELECT d.subscriptionType, COUNT(d) FROM Dealer d GROUP BY d.subscriptionType")
    java.util.List<Object[]> countBySubscriptionTypeGlobal();

    /**
     * Per-tenant count grouped by subscription type.
     *
     * @return list of [SubscriptionType, count] pairs
     */
    @Query("SELECT d.subscriptionType, COUNT(d) FROM Dealer d WHERE d.tenantId = :tenantId GROUP BY d.subscriptionType")
    java.util.List<Object[]> countBySubscriptionTypeForTenant(String tenantId);

    boolean existsByEmailAndTenantId(String email, String tenantId);
}
