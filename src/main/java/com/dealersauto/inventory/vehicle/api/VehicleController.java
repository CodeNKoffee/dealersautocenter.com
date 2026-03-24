package com.dealersauto.inventory.vehicle.api;

import com.dealersauto.inventory.vehicle.application.VehicleService;
import com.dealersauto.inventory.vehicle.application.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
 * REST controller for the Vehicle resource.
 *
 * <h3>Notable design decisions</h3>
 * <ul>
 *   <li><b>Filter parameters</b> are bound via {@code @ModelAttribute} to
 *       a dedicated {@link VehicleFilterRequest} record, keeping the
 *       method signature clean.</li>
 *   <li><b>Pageable</b> is resolved by Spring Data Web automatically from
 *       {@code ?page=}, {@code ?size=}, {@code ?sort=} query params.</li>
 *   <li>The {@code @RequestHeader("X-Tenant-Id")} parameter is present only
 *       for Swagger documentation; the actual tenant is read from
 *       {@link com.dealersauto.inventory.shared.tenant.TenantContext}.</li>
 * </ul>
 */
@Tag(name = "Vehicles", description = "CRUD + filtered queries on vehicles – tenant-scoped")
@RestController
@RequestMapping("/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    // ---------------------------------------------------------------
    // POST /vehicles
    // ---------------------------------------------------------------

    @Operation(summary = "Register a new vehicle",
               responses = {
                   @ApiResponse(responseCode = "201", description = "Vehicle created"),
                   @ApiResponse(responseCode = "400", description = "Validation error"),
                   @ApiResponse(responseCode = "403", description = "Dealer belongs to a different tenant"),
                   @ApiResponse(responseCode = "404", description = "Dealer not found")
               })
    @PostMapping
    public ResponseEntity<VehicleResponse> create(
            @Parameter(description = "Tenant identifier", required = true,
                       schema = @Schema(type = "string"))
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @Valid @RequestBody CreateVehicleRequest request) {

        VehicleResponse response = vehicleService.createVehicle(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    // ---------------------------------------------------------------
    // GET /vehicles/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Get a vehicle by ID")
    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponse> getById(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id) {
        return ResponseEntity.ok(vehicleService.getVehicle(id));
    }

    // ---------------------------------------------------------------
    // GET /vehicles  (filtered + paginated)
    // ---------------------------------------------------------------

    @Operation(
        summary = "List vehicles with optional filters",
        description = """
            Supports query parameters:
            - **model** – partial, case-insensitive model name match
            - **status** – AVAILABLE | SOLD
            - **priceMin** / **priceMax** – inclusive price range
            - **subscription=PREMIUM** – only vehicles of PREMIUM dealers (still tenant-scoped)
            - **page**, **size**, **sort** – Spring Data pagination
            """
    )
    @GetMapping
    public ResponseEntity<Page<VehicleResponse>> list(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @ParameterObject @ModelAttribute VehicleFilterRequest filter,
            @ParameterObject @PageableDefault(size = 20, sort = "model") Pageable pageable) {
        return ResponseEntity.ok(vehicleService.listVehicles(filter, pageable));
    }

    // ---------------------------------------------------------------
    // PATCH /vehicles/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Partially update a vehicle (PATCH semantics)")
    @PatchMapping("/{id}")
    public ResponseEntity<VehicleResponse> patch(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id,
            @Valid @RequestBody PatchVehicleRequest request) {
        return ResponseEntity.ok(vehicleService.patchVehicle(id, request));
    }

    // ---------------------------------------------------------------
    // DELETE /vehicles/{id}
    // ---------------------------------------------------------------

    @Operation(summary = "Delete a vehicle")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Tenant-Id") String tenantHeader,
            @PathVariable UUID id) {
        vehicleService.deleteVehicle(id);
        return ResponseEntity.noContent().build();
    }
}
