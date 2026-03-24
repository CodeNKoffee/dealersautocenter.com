package com.dealersauto.inventory.dealer.api;

import com.dealersauto.inventory.dealer.application.DealerService;
import com.dealersauto.inventory.dealer.application.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * REST controller for the Dealer resource.
 *
 * <p>All endpoints require a valid {@code X-Tenant-Id} header (enforced by
 * {@link com.dealersauto.inventory.shared.tenant.TenantInterceptor}) and a
 * valid Bearer JWT (enforced by
 * {@link com.dealersauto.inventory.shared.security.SecurityConfig}).</p>
 *
 * <p>The controller is intentionally thin – it validates input, delegates to
 * {@link DealerService}, and maps the result to an HTTP response.</p>
 */
@Tag(name = "Dealers", description = "CRUD operations on dealers – tenant-scoped")
@RestController
@RequestMapping("/dealers")
@RequiredArgsConstructor
public class DealerController {

    private final DealerService dealerService;

    // ---------------------------------------------------------------
    // POST /dealers
    // ---------------------------------------------------------------

    @Operation(
        summary = "Create a dealer",
        responses = {
            @ApiResponse(responseCode = "201", description = "Dealer created"),
            @ApiResponse(responseCode = "400", description = "Validation error or missing tenant header"),
            @ApiResponse(responseCode = "401", description = "Unauthenticated")
        }
    )
    @PostMapping
    public ResponseEntity<DealerResponse> create(
            @Parameter(description = "Tenant identifier", required = true,
                       schema = @Schema(type = "string"))
            @RequestHeader("X-Tenant-Id") String tenantHeader,    // kept for Swagger docs
            @Valid @RequestBody CreateDealerRequest request) {

        DealerResponse response = dealerService.createDealer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    // ---------------------------------------------------------------
    // GET /dealers/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Get a dealer by ID")
    @GetMapping("/{id}")
    public ResponseEntity<DealerResponse> getById(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id) {
        return ResponseEntity.ok(dealerService.getDealer(id));
    }

    // ---------------------------------------------------------------
    // GET /dealers  (paginated + sortable)
    // ---------------------------------------------------------------

    @Operation(summary = "List all dealers (paginated)",
               description = "Supports ?page=0&size=20&sort=name,asc")
    @GetMapping
    public ResponseEntity<Page<DealerResponse>> list(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(dealerService.listDealers(pageable));
    }

    // ---------------------------------------------------------------
    // PATCH /dealers/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Partially update a dealer (PATCH semantics – null fields ignored)")
    @PatchMapping("/{id}")
    public ResponseEntity<DealerResponse> patch(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id,
            @Valid @RequestBody PatchDealerRequest request) {
        return ResponseEntity.ok(dealerService.patchDealer(id, request));
    }

    // ---------------------------------------------------------------
    // DELETE /dealers/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Delete a dealer and all their vehicles (CASCADE)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id) {
        dealerService.deleteDealer(id);
        return ResponseEntity.noContent().build();
    }
}
