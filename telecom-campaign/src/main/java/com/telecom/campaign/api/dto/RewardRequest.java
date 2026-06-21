package com.telecom.campaign.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RewardRequest {

    @NotNull(message = "agentId is required")
    private Long agentId;

    @NotBlank(message = "customerName is required")
    private String customerName;
}
