package com.telecom.campaign.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a purchase record imported from the monthly CSV report.
 * Used to determine whether a rewarded customer actually made a successful purchase.
 * customerId must match Reward.customerId (customer's SSN) to link the two records.
 */
@Entity
@Table(
    name = "purchase_records",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_customer_purchase_date",
        columnNames = {"customer_id", "purchase_date"}
    )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Must match Reward.customerId to link the records */
    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** e.g. SUCCESSFUL, FAILED, PENDING */
    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "imported_at", updatable = false)
    private LocalDateTime importedAt;

    @PrePersist
    protected void onImport() {
        importedAt = LocalDateTime.now();
    }
}
