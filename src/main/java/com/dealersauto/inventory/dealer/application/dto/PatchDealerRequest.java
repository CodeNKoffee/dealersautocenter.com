package com.dealersauto.inventory.dealer.application.dto;

import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;

/** All fields optional – only non-null values are applied. */
@Schema(description = "Partial update payload for a dealer")
public record PatchDealerRequest(
    @Schema(example = "Sunset Auto")         String           name,
    @Email @Schema(example = "new@auto.com") String           email,
    @Schema(example = "BASIC")               SubscriptionType subscriptionType
) {}
