package com.telecom.campaign.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;

/**
 * Campaign business rules loaded from application.properties.
 * Centralised here so every service reads from one place.
 */
@Configuration
@Getter
@Slf4j
public class AppConfig {

    @Value("${campaign.start-date}")
    private String campaignStartDateStr;

    @Value("${campaign.duration-days:7}")
    private int durationDays;

    @Value("${campaign.max-rewards-per-agent-per-day:5}")
    private int maxRewardsPerAgentPerDay;

    private LocalDate campaignStartDate;
    private LocalDate campaignEndDate;

    @PostConstruct
    public void init() {
        campaignStartDate = LocalDate.parse(campaignStartDateStr);
        campaignEndDate = campaignStartDate.plusDays(durationDays - 1);
        log.info("Campaign active from {} to {} | max {}/agent/day",
                campaignStartDate, campaignEndDate, maxRewardsPerAgentPerDay);
    }

    public boolean isWithinCampaignPeriod(LocalDate date) {
        return !date.isBefore(campaignStartDate) && !date.isAfter(campaignEndDate);
    }
}
