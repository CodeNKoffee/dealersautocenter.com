package com.dealersauto.inventory.vehicle.application;

import com.dealersauto.inventory.dealer.domain.Dealer;
import com.dealersauto.inventory.dealer.infrastructure.DealerRepository;
import com.dealersauto.inventory.shared.exception.CrossTenantAccessException;
import com.dealersauto.inventory.shared.exception.ResourceNotFoundException;
import com.dealersauto.inventory.shared.exception.TenantRequiredException;
import com.dealersauto.inventory.shared.tenant.TenantContext;
import com.dealersauto.inventory.vehicle.application.dto.*;
import com.dealersauto.inventory.vehicle.domain.Vehicle;
import com.dealersauto.inventory.vehicle.infrastructure.VehicleRepository;
import com.dealersauto.inventory.vehicle.infrastructure.VehicleSpecifications;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Application service for the Vehicle module.
 *
 * <h3>Tenant enforcement</h3>
 * <ol>
 *   <li>Every operation reads the caller's tenant from {@link TenantContext}.</li>
 *   <li>The base {@code Specification} always ANDs in a {@code tenant_id = ?}
 *       predicate before any other filter is applied.</li>
 *   <li>For mutating operations (PATCH, DELETE) the service additionally
 *       confirms the resource's {@code tenantId} matches the caller's –
 *       throwing {@link CrossTenantAccessException} (HTTP 403) if not.</li>
 * </ol>
 *
 * <h3>PREMIUM subscription query</h3>
 * <p>When {@code subscription=PREMIUM} is supplied the service adds a JOIN
 * predicate to filter only vehicles whose dealer has
 * {@code subscriptionType = PREMIUM}, <em>within the caller's tenant</em>.
 * See {@link VehicleSpecifications#withPremiumDealers()}.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final DealerRepository  dealerRepository;
    private final VehicleMapper     vehicleMapper;

    // ---------------------------------------------------------------
    // CREATE
    // ---------------------------------------------------------------

    @Transactional
    public VehicleResponse createVehicle(CreateVehicleRequest request) {
        String tenantId = requireTenant();

        // Resolve and tenant-validate the dealer
        Dealer dealer = dealerRepository.findById(request.dealerId())
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found: " + request.dealerId()));

        if (!dealer.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Dealer does not belong to your tenant.");
        }

        Vehicle vehicle = vehicleMapper.toEntity(request);
        vehicle.setTenantId(tenantId);
        vehicle.setDealer(dealer);

        Vehicle saved = vehicleRepository.save(vehicle);
        log.info("Vehicle created: {} [dealer={}, tenant={}]", saved.getId(), dealer.getId(), tenantId);
        return vehicleMapper.toResponse(saved);
    }

    // ---------------------------------------------------------------
    // READ
    // ---------------------------------------------------------------

    public VehicleResponse getVehicle(UUID id) {
        String tenantId = requireTenant();
        Vehicle vehicle = findByIdAndTenant(id, tenantId);
        return vehicleMapper.toResponse(vehicle);
    }

    /**
     * Paginated vehicle listing with optional filters.
     *
     * <p>The Specification approach lets us avoid a combinatorial explosion
     * of query methods.  Every filter is composed with AND; the tenant guard
     * is always the first predicate.</p>
     */
    public Page<VehicleResponse> listVehicles(VehicleFilterRequest filter, Pageable pageable) {
        String tenantId = requireTenant();

        Specification<Vehicle> spec = VehicleSpecifications.forTenant(tenantId);

        if (filter.model() != null && !filter.model().isBlank()) {
            spec = spec.and(VehicleSpecifications.withModel(filter.model()));
        }
        if (filter.status() != null) {
            spec = spec.and(VehicleSpecifications.withStatus(filter.status()));
        }
        if (filter.priceMin() != null) {
            spec = spec.and(VehicleSpecifications.withPriceMin(filter.priceMin()));
        }
        if (filter.priceMax() != null) {
            spec = spec.and(VehicleSpecifications.withPriceMax(filter.priceMax()));
        }
        if ("PREMIUM".equalsIgnoreCase(filter.subscription())) {
            spec = spec.and(VehicleSpecifications.withPremiumDealers());
        }

        return vehicleRepository.findAll(spec, pageable)
                                .map(vehicleMapper::toResponse);
    }

    // ---------------------------------------------------------------
    // UPDATE (PATCH)
    // ---------------------------------------------------------------

    @Transactional
    public VehicleResponse patchVehicle(UUID id, PatchVehicleRequest request) {
        String tenantId = requireTenant();
        Vehicle vehicle = findByIdAndTenant(id, tenantId);
        vehicleMapper.patchEntity(request, vehicle);
        return vehicleMapper.toResponse(vehicle);
    }

    // ---------------------------------------------------------------
    // DELETE
    // ---------------------------------------------------------------

    @Transactional
    public void deleteVehicle(UUID id) {
        String tenantId = requireTenant();
        Vehicle vehicle = findByIdAndTenant(id, tenantId);
        vehicleRepository.delete(vehicle);
        log.info("Vehicle deleted: {} [tenant={}]", id, tenantId);
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private String requireTenant() {
        String t = TenantContext.getCurrentTenant();
        if (t == null || t.isBlank()) throw new TenantRequiredException();
        return t;
    }

    private Vehicle findByIdAndTenant(UUID id, String tenantId) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));
        if (!vehicle.getTenantId().equals(tenantId)) throw new CrossTenantAccessException();
        return vehicle;
    }
}
