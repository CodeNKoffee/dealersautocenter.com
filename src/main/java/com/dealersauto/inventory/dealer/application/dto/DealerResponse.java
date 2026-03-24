package com.dealersauto.inventory.dealer.application.dto;

import com.dealersauto.inventory.dealer.domain.SubscriptionType;
import java.time.Instant;
import java.util.UUID;

public record DealerResponse(
    UUID             id,
    String           tenantId,
    String           name,
    String           email,
    SubscriptionType subscriptionType,
    Instant          createdAt,
    Instant          updatedAt
) {}
