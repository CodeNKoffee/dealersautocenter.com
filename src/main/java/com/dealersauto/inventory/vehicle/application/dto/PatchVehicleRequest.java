package com.dealersauto.inventory.vehicle.application.dto;

import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

/** All fields optional – null means "do not change". */
@Schema(description = "Partial update payload for a vehicle")
public record PatchVehicleRequest(
    @Schema(example = "Honda Civic 2024")            String        model,
    @DecimalMin("0.00") @Schema(example = "19999.00") BigDecimal   price,
    @Schema(example = "SOLD")                        VehicleStatus status
) {}
