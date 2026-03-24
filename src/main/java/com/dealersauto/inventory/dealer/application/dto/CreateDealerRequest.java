package com.dealersauto.inventory.dealer.application.dto;

import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payload to create a new dealer")
public record CreateDealerRequest(
    @NotBlank  @Schema(example = "Sunrise Auto")            String           name,
    @NotBlank  @Email @Schema(example = "info@sunrise.com") String           email,
    @NotNull   @Schema(example = "PREMIUM")                 SubscriptionType subscriptionType
) {}
