package com.dealersauto.inventory.vehicle;

import com.dealersauto.inventory.dealer.domain.Dealer;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import com.dealersauto.inventory.dealer.infrastructure.DealerRepository;
import com.dealersauto.inventory.shared.exception.CrossTenantAccessException;
import com.dealersauto.inventory.shared.exception.ResourceNotFoundException;
import com.dealersauto.inventory.shared.tenant.TenantContext;
import com.dealersauto.inventory.vehicle.application.VehicleService;
import com.dealersauto.inventory.vehicle.application.dto.*;
import com.dealersauto.inventory.vehicle.domain.Vehicle;
import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import com.dealersauto.inventory.vehicle.infrastructure.VehicleRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock  VehicleRepository vehicleRepository;
    @Mock  DealerRepository  dealerRepository;
    @Spy   VehicleMapper vehicleMapper = Mappers.getMapper(VehicleMapper.class);

    @InjectMocks VehicleService vehicleService;

    private static final String TENANT_A = "tenant-a";
    private static final String TENANT_B = "tenant-b";
    private static final UUID DEALER_ID  = UUID.randomUUID();
    private static final UUID VEHICLE_ID = UUID.randomUUID();

    @BeforeEach  void setTenant()   { TenantContext.setCurrentTenant(TENANT_A); }
    @AfterEach   void clearTenant() { TenantContext.clear(); }

    // ----------------------------------------------------------------
    // createVehicle
    // ----------------------------------------------------------------

    @Test
    @DisplayName("createVehicle – happy path assigns tenantId from context")
    void createVehicle_setsCorrectTenant() {
        Dealer dealer = buildDealer(DEALER_ID, TENANT_A, SubscriptionType.PREMIUM);
        when(dealerRepository.findById(DEALER_ID)).thenReturn(Optional.of(dealer));
        when(vehicleRepository.save(any())).thenAnswer(inv -> {
            Vehicle v = inv.getArgument(0); v.setId(VEHICLE_ID); return v;
        });

        var req  = new CreateVehicleRequest(DEALER_ID, "Toyota Corolla", new BigDecimal("24999"), VehicleStatus.AVAILABLE);
        var resp = vehicleService.createVehicle(req);

        assertThat(resp.tenantId()).isEqualTo(TENANT_A);
        assertThat(resp.dealerId()).isEqualTo(DEALER_ID);
    }

    @Test
    @DisplayName("createVehicle – dealer belongs to different tenant → 403")
    void createVehicle_dealerCrossTenant_throws403() {
        Dealer dealer = buildDealer(DEALER_ID, TENANT_B, SubscriptionType.BASIC);
        when(dealerRepository.findById(DEALER_ID)).thenReturn(Optional.of(dealer));

        var req = new CreateVehicleRequest(DEALER_ID, "BMW X5", new BigDecimal("75000"), VehicleStatus.AVAILABLE);
        assertThatThrownBy(() -> vehicleService.createVehicle(req))
                .isInstanceOf(CrossTenantAccessException.class);
        verify(vehicleRepository, never()).save(any());
    }

    // ----------------------------------------------------------------
    // listVehicles – subscription=PREMIUM filter
    // ----------------------------------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("listVehicles – subscription=PREMIUM delegates correct Specification")
    void listVehicles_premiumFilter_callsSpecification() {
        var filter   = new VehicleFilterRequest(null, null, null, null, "PREMIUM");
        var pageable = PageRequest.of(0, 20);
        when(vehicleRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        vehicleService.listVehicles(filter, pageable);

        // Verify that findAll(Specification, Pageable) was called (not the plain findAll)
        verify(vehicleRepository).findAll(any(Specification.class), eq(pageable));
    }

    // ----------------------------------------------------------------
    // getVehicle
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getVehicle – cross-tenant → 403")
    void getVehicle_crossTenant_throws403() {
        Vehicle v = buildVehicle(VEHICLE_ID, TENANT_B);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(v));

        assertThatThrownBy(() -> vehicleService.getVehicle(VEHICLE_ID))
                .isInstanceOf(CrossTenantAccessException.class);
    }

    @Test
    @DisplayName("getVehicle – not found → 404")
    void getVehicle_notFound_throws404() {
        when(vehicleRepository.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> vehicleService.getVehicle(VEHICLE_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // deleteVehicle
    // ----------------------------------------------------------------

    @Test
    @DisplayName("deleteVehicle – wrong tenant → 403, never deletes")
    void deleteVehicle_crossTenant_throws403() {
        Vehicle v = buildVehicle(VEHICLE_ID, TENANT_B);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(v));

        assertThatThrownBy(() -> vehicleService.deleteVehicle(VEHICLE_ID))
                .isInstanceOf(CrossTenantAccessException.class);
        verify(vehicleRepository, never()).delete(any(Vehicle.class));
    }

    // ----------------------------------------------------------------
    // helpers
    // ----------------------------------------------------------------

    private Dealer buildDealer(UUID id, String tenantId, SubscriptionType sub) {
        return Dealer.builder().id(id).tenantId(tenantId)
                .name("Test Dealer").email("d@d.com").subscriptionType(sub).build();
    }

    private Vehicle buildVehicle(UUID id, String tenantId) {
        Dealer d = buildDealer(DEALER_ID, tenantId, SubscriptionType.BASIC);
        return Vehicle.builder().id(id).tenantId(tenantId).dealer(d)
                .model("Test Model").price(new BigDecimal("10000"))
                .status(VehicleStatus.AVAILABLE).build();
    }
}
