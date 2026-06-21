package com.telecom.campaign.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Result item from the merged campaign report.
 * One row per reward, enriched with the customer's purchase data (if any).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CampaignResultDto {

    private Long rewardId;
    private Long agentId;
    private String customerId;
    private String customerName;
    private LocalDate rewardDate;
    private boolean soapVerified;

    /** true when a SUCCESSFUL purchase record exists for this customer */
    private boolean purchased;
    private BigDecimal purchaseAmount;
    private LocalDate purchaseDate;
    private String purchaseStatus;

    /** Aggregated statistics for the whole campaign */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Summary {
        private long totalRewarded;
        private long purchased;
        private long notPurchased;
    }
}
