package com.dealersauto.inventory.vehicle.application.dto;

import com.dealersauto.inventory.vehicle.domain.VehicleStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VehicleResponse(
    UUID          id,
    String        tenantId,
    UUID          dealerId,
    String        dealerName,
    String        model,
    BigDecimal    price,
    VehicleStatus status,
    Instant       createdAt,
    Instant       updatedAt
) {}
