package com.dealersauto.inventory.dealer.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Aggregate root for the Dealer domain.
 *
 * <p>Every dealer is scoped to a {@code tenantId}.  The combination of
 * {@code email + tenantId} is unique (a dealer email can exist in
 * multiple tenants but not twice within the same tenant).</p>
 *
 * <p>The {@code @Table(uniqueConstraints)} mirrors the DB-level constraint
 * in the Flyway migration so Hibernate's schema validation passes.</p>
 */
@Entity
@Table(
    name = "dealers",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_dealer_email_tenant",
        columnNames = {"email", "tenant_id"}
    )
)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dealer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_type", nullable = false, length = 20)
    private SubscriptionType subscriptionType;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
