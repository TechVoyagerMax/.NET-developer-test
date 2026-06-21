package com.telecom.campaign.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class RewardResponse {

    private Long id;
    private Long agentId;
    private String customerId;
    private String customerName;
    private LocalDate rewardDate;
    private boolean soapVerified;
    private int dailyRewardCount;
    private int maxDailyLimit;
}
