package com.telecom.campaign.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a discount reward submitted by an agent for a specific customer.
 * The unique constraint prevents an agent from rewarding the same customer twice on the same day.
 * customerId is the customer's SSN returned by the SOAP FindPerson service.
 */
@Entity
@Table(
    name = "rewards",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_agent_customer_date",
        columnNames = {"agent_id", "customer_id", "reward_date"}
    )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Reward {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "agent_id", nullable = false)
    private Long agentId;

    /** SSN from SOAP service, or "UNVERIFIED-<NAME>" when SOAP is unreachable */
    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "reward_date", nullable = false)
    private LocalDate rewardDate;

    /** true when the customer was confirmed via the SOAP FindPerson service */
    @Column(name = "soap_verified", nullable = false)
    private boolean soapVerified;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
