package com.dealersauto.inventory.vehicle.application.dto;

import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Payload to register a new vehicle")
public record CreateVehicleRequest(
    @NotNull  @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID          dealerId,
    @NotBlank @Schema(example = "Toyota Corolla 2024")                   String        model,
    @NotNull  @DecimalMin("0.00") @Schema(example = "24999.99")          BigDecimal    price,
    @NotNull  @Schema(example = "AVAILABLE")                             VehicleStatus status
) {}
