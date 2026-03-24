package com.dealersauto.inventory.dealer;

import com.dealersauto.inventory.dealer.application.DealerService;
import com.dealersauto.inventory.dealer.application.dto.*;
import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import com.dealersauto.inventory.dealer.api.DealerController;
import com.dealersauto.inventory.shared.exception.CrossTenantAccessException;
import com.dealersauto.inventory.shared.exception.GlobalExceptionHandler;
import com.dealersauto.inventory.shared.security.JwtAuthFilter;
import com.dealersauto.inventory.shared.security.JwtService;
import com.dealersauto.inventory.shared.tenant.TenantContext;
import com.dealersauto.inventory.shared.tenant.TenantInterceptor;
import com.dealersauto.inventory.shared.web.WebConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web-layer slice test for {@link DealerController}.
 *
 * <p>Uses {@code @WebMvcTest} so only the web layer is loaded (no real DB).
 * The service is mocked via {@code @MockBean}.</p>
 */
@WebMvcTest(DealerController.class)
@Import({GlobalExceptionHandler.class, TenantInterceptor.class, WebConfig.class})
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
class DealerControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean DealerService dealerService;
    @MockBean JwtService    jwtService;
    @MockBean JwtAuthFilter jwtAuthFilter;

    private static final String TENANT = "tenant-001";
    private static final UUID   ID     = UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6");

    @BeforeEach
    void setTenant() { 
        TenantContext.setCurrentTenant(TENANT); 
    }

    @AfterEach
    void clearTenant() { 
        TenantContext.clear(); 
    }

    // ----------------------------------------------------------------
    // Missing X-Tenant-Id → 400
    // ----------------------------------------------------------------

    @Test
    @DisplayName("GET /dealers/{id} – missing X-Tenant-Id header → 400")
    void missingTenantHeader_returns400() throws Exception {
        mockMvc.perform(get("/dealers/{id}", ID))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.message").value(
                   org.hamcrest.Matchers.containsString("X-Tenant-Id")));
    }

    // ----------------------------------------------------------------
    // GET /dealers/{id}
    // ----------------------------------------------------------------

    @Test
    @DisplayName("GET /dealers/{id} – returns 200 with dealer")
    void getById_returns200() throws Exception {
        DealerResponse resp = buildResponse(ID, TENANT);
        when(dealerService.getDealer(ID)).thenReturn(resp);

        mockMvc.perform(get("/dealers/{id}", ID)
                    .header("X-Tenant-Id", TENANT))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(ID.toString()))
               .andExpect(jsonPath("$.tenantId").value(TENANT))
               .andExpect(jsonPath("$.subscriptionType").value("PREMIUM"));
    }

    // ----------------------------------------------------------------
    // Cross-tenant → 403
    // ----------------------------------------------------------------

    @Test
    @DisplayName("GET /dealers/{id} – cross-tenant access → 403")
    void crossTenantAccess_returns403() throws Exception {
        when(dealerService.getDealer(ID)).thenThrow(new CrossTenantAccessException());

        mockMvc.perform(get("/dealers/{id}", ID)
                    .header("X-Tenant-Id", TENANT))
               .andExpect(status().isForbidden());
    }

    // ----------------------------------------------------------------
    // POST /dealers
    // ----------------------------------------------------------------

    @Test
    @DisplayName("POST /dealers – valid request → 201 with Location header")
    void createDealer_returns201() throws Exception {
        CreateDealerRequest req = new CreateDealerRequest("Sunrise", "info@sunrise.com", SubscriptionType.PREMIUM);
        DealerResponse resp = buildResponse(ID, TENANT);
        when(dealerService.createDealer(any())).thenReturn(resp);

        mockMvc.perform(post("/dealers")
                    .header("X-Tenant-Id", TENANT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
               .andExpect(status().isCreated())
               .andExpect(header().string("Location",
                   org.hamcrest.Matchers.containsString(ID.toString())));
    }

    @Test
    @DisplayName("POST /dealers – blank name → 400 validation error")
    void createDealer_blankName_returns400() throws Exception {
        CreateDealerRequest req = new CreateDealerRequest("", "info@sunrise.com", SubscriptionType.BASIC);

        mockMvc.perform(post("/dealers")
                    .header("X-Tenant-Id", TENANT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    // ----------------------------------------------------------------
    // DELETE /dealers/{id}
    // ----------------------------------------------------------------

    @Test
    @DisplayName("DELETE /dealers/{id} – success → 204 No Content")
    void deleteDealer_returns204() throws Exception {
        doNothing().when(dealerService).deleteDealer(ID);

        mockMvc.perform(delete("/dealers/{id}", ID)
                    .header("X-Tenant-Id", TENANT))
               .andExpect(status().isNoContent());

        verify(dealerService).deleteDealer(ID);
    }

    // ----------------------------------------------------------------
    // GET /dealers (paginated)
    // ----------------------------------------------------------------

    @Test
    @DisplayName("GET /dealers – returns paginated list")
    void listDealers_returnsPaginatedResponse() throws Exception {
        DealerResponse resp = buildResponse(ID, TENANT);
        when(dealerService.listDealers(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(resp)));

        mockMvc.perform(get("/dealers")
                    .header("X-Tenant-Id", TENANT)
                    .param("page", "0")
                    .param("size", "10"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
               .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ----------------------------------------------------------------
    // helpers
    // ----------------------------------------------------------------

    private DealerResponse buildResponse(UUID id, String tenantId) {
        return new DealerResponse(id, tenantId, "Sunrise Auto",
                "info@sunrise.com", SubscriptionType.PREMIUM,
                Instant.now(), Instant.now());
    }
}
