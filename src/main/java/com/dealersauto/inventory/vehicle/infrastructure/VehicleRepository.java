package com.dealersauto.inventory.vehicle.infrastructure;

import com.dealersauto.inventory.vehicle.domain.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Extends {@link JpaSpecificationExecutor} to support the rich filtering
 * API on {@code GET /vehicles} (model, status, priceMin, priceMax,
 * subscription=PREMIUM) via composable {@code Specification} predicates
 * defined in {@link VehicleSpecifications}.
 */
@Repository
public interface VehicleRepository
        extends JpaRepository<Vehicle, UUID>, JpaSpecificationExecutor<Vehicle> {

    Optional<Vehicle> findByIdAndTenantId(UUID id, String tenantId);

    boolean existsByIdAndTenantId(UUID id, String tenantId);

    Page<Vehicle> findAllByTenantId(String tenantId, Pageable pageable);
}
