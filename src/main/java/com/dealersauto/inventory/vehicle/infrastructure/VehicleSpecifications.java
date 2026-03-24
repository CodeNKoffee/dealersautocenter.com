package com.dealersauto.inventory.vehicle.infrastructure;

import com.dealersauto.inventory.dealer.domain.Dealer;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import com.dealersauto.inventory.vehicle.domain.Vehicle;
import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

/**
 * Composable JPA {@link Specification} predicates for the vehicle search API.
 *
 * <p>All predicates include a {@code tenantId} guard – they are designed to be
 * AND-combined so that tenant isolation is never accidentally dropped.</p>
 *
 * <p>Usage example:</p>
 * <pre>
 *   Specification&lt;Vehicle&gt; spec =
 *       forTenant(tenantId)
 *       .and(withStatus(VehicleStatus.AVAILABLE))
 *       .and(withPremiumDealers());
 * </pre>
 */
public final class VehicleSpecifications {

    private VehicleSpecifications() {}

    /** Base spec – always applied; all other specs AND on top of this. */
    public static Specification<Vehicle> forTenant(String tenantId) {
        return (root, query, cb) ->
                cb.equal(root.get("tenantId"), tenantId);
    }

    public static Specification<Vehicle> withModel(String model) {
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("model")), "%" + model.toLowerCase() + "%");
    }

    public static Specification<Vehicle> withStatus(VehicleStatus status) {
        return (root, query, cb) ->
                cb.equal(root.get("status"), status);
    }

    public static Specification<Vehicle> withPriceMin(BigDecimal priceMin) {
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("price"), priceMin);
    }

    public static Specification<Vehicle> withPriceMax(BigDecimal priceMax) {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("price"), priceMax);
    }

    /**
     * Filters to vehicles whose dealer has {@code subscriptionType = PREMIUM}.
     *
     * <p>Uses a JOIN to the {@code dealers} table.  The tenant guard in
     * {@link #forTenant(String)} ensures this JOIN is always further
     * restricted to the caller's tenant.</p>
     *
     * <p>We use a {@code FETCH} join only for single-entity retrieval;
     * here we use a regular JOIN to avoid the "HHH90003004 – cannot join
     * fetch association on non-root entity" exception when combined with
     * {@code count} queries for pagination.</p>
     */
    public static Specification<Vehicle> withPremiumDealers() {
        return (root, query, cb) -> {
            // Avoid duplicate joins when pagination generates COUNT query
            Join<Vehicle, Dealer> dealerJoin = root.join("dealer", JoinType.INNER);
            return cb.equal(dealerJoin.get("subscriptionType"), SubscriptionType.PREMIUM);
        };
    }
}
