package com.dealersauto.inventory.vehicle.application.dto;

import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** Query-string filter parameters for GET /vehicles */
public record VehicleFilterRequest(
    @Schema(example = "Corolla",
            description = "Partial, case-insensitive model name match")  String        model,
    @Schema(example = "AVAILABLE")                                        VehicleStatus status,
    @Schema(example = "10000.00")                                         BigDecimal    priceMin,
    @Schema(example = "50000.00")                                         BigDecimal    priceMax,
    @Schema(example = "PREMIUM",
            description = "Filter to vehicles of PREMIUM dealers only")  String        subscription
) {}
