package com.dealersauto.inventory.dealer;

import com.dealersauto.inventory.dealer.application.DealerService;
import com.dealersauto.inventory.dealer.application.dto.*;
import com.dealersauto.inventory.dealer.domain.Dealer;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import com.dealersauto.inventory.dealer.infrastructure.DealerRepository;
import com.dealersauto.inventory.shared.exception.CrossTenantAccessException;
import com.dealersauto.inventory.shared.exception.ResourceNotFoundException;
import com.dealersauto.inventory.shared.tenant.TenantContext;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pure unit test for {@link DealerService}.
 * No Spring context – uses Mockito and MapStruct's generated impl.
 */
@ExtendWith(MockitoExtension.class)
class DealerServiceTest {

    @Mock
    DealerRepository dealerRepository;

    @Spy
    DealerMapper dealerMapper = Mappers.getMapper(DealerMapper.class);

    @InjectMocks
    DealerService dealerService;

    private static final String TENANT_A = "tenant-a";
    private static final String TENANT_B = "tenant-b";

    @BeforeEach
    void setUp() {
        TenantContext.setCurrentTenant(TENANT_A);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    // ----------------------------------------------------------------
    // createDealer
    // ----------------------------------------------------------------

    @Test
    @DisplayName("createDealer – happy path saves entity with correct tenantId")
    void createDealer_savesWithTenant() {
        var request = new CreateDealerRequest("Sunrise Auto", "info@sunrise.com", SubscriptionType.PREMIUM);
        when(dealerRepository.existsByEmailAndTenantId(any(), any())).thenReturn(false);
        when(dealerRepository.save(any(Dealer.class))).thenAnswer(inv -> {
            Dealer d = inv.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });

        var response = dealerService.createDealer(request);

        assertThat(response.tenantId()).isEqualTo(TENANT_A);
        assertThat(response.name()).isEqualTo("Sunrise Auto");
        assertThat(response.subscriptionType()).isEqualTo(SubscriptionType.PREMIUM);
        verify(dealerRepository).save(argThat(d -> TENANT_A.equals(d.getTenantId())));
    }

    @Test
    @DisplayName("createDealer – duplicate email in same tenant throws")
    void createDealer_duplicateEmail_throws() {
        when(dealerRepository.existsByEmailAndTenantId("dup@auto.com", TENANT_A)).thenReturn(true);
        var request = new CreateDealerRequest("X", "dup@auto.com", SubscriptionType.BASIC);

        assertThatThrownBy(() -> dealerService.createDealer(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    // ----------------------------------------------------------------
    // getDealer
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getDealer – returns dealer for correct tenant")
    void getDealer_correctTenant_returnsResponse() {
        UUID id = UUID.randomUUID();
        Dealer dealer = buildDealer(id, TENANT_A);
        when(dealerRepository.findById(id)).thenReturn(Optional.of(dealer));

        var response = dealerService.getDealer(id);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.tenantId()).isEqualTo(TENANT_A);
    }

    @Test
    @DisplayName("getDealer – dealer exists in different tenant → 403")
    void getDealer_crossTenant_throws403() {
        UUID id = UUID.randomUUID();
        Dealer dealer = buildDealer(id, TENANT_B);        // belongs to B
        when(dealerRepository.findById(id)).thenReturn(Optional.of(dealer));

        assertThatThrownBy(() -> dealerService.getDealer(id))
                .isInstanceOf(CrossTenantAccessException.class);
    }

    @Test
    @DisplayName("getDealer – unknown id → 404")
    void getDealer_unknownId_throws404() {
        UUID id = UUID.randomUUID();
        when(dealerRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dealerService.getDealer(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // deleteDealer
    // ----------------------------------------------------------------

    @Test
    @DisplayName("deleteDealer – removes entity for correct tenant")
    void deleteDealer_correctTenant_deletes() {
        UUID id = UUID.randomUUID();
        Dealer dealer = buildDealer(id, TENANT_A);
        when(dealerRepository.findById(id)).thenReturn(Optional.of(dealer));

        dealerService.deleteDealer(id);

        verify(dealerRepository).delete(dealer);
    }

    @Test
    @DisplayName("deleteDealer – cross-tenant attempt blocked → 403")
    void deleteDealer_crossTenant_throws403() {
        UUID id = UUID.randomUUID();
        Dealer dealer = buildDealer(id, TENANT_B);
        when(dealerRepository.findById(id)).thenReturn(Optional.of(dealer));

        assertThatThrownBy(() -> dealerService.deleteDealer(id))
                .isInstanceOf(CrossTenantAccessException.class);
        verify(dealerRepository, never()).delete(any());
    }

    // ----------------------------------------------------------------
    // helpers
    // ----------------------------------------------------------------

    private Dealer buildDealer(UUID id, String tenantId) {
        return Dealer.builder()
                .id(id)
                .tenantId(tenantId)
                .name("Test Dealer")
                .email("test@dealer.com")
                .subscriptionType(SubscriptionType.BASIC)
                .build();
    }
}
