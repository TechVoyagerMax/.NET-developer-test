package com.telecom.campaign.service;

import com.telecom.campaign.api.dto.RewardRequest;
import com.telecom.campaign.api.dto.RewardResponse;
import com.telecom.campaign.config.AppConfig;
import com.telecom.campaign.domain.model.Reward;
import com.telecom.campaign.domain.repository.RewardRepository;
import com.telecom.campaign.soap.model.PersonInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RewardService {

    private final RewardRepository rewardRepository;
    private final AgentService agentService;
    private final CustomerLookupService customerLookupService;
    private final AppConfig appConfig;

    /**
     * Submits a new customer reward.
     *
     * Business rules enforced:
     *   1. Today must be within the 7-day campaign window.
     *   2. The agent must exist in the database.
     *   3. The agent must not have reached the 5-per-day limit.
     *   4. The same customer cannot be rewarded twice by the same agent on the same day.
     *   5. The customer is looked up via SOAP; if unreachable, reward is stored as unverified.
     */
    @Transactional
    public RewardResponse submit(RewardRequest request) {
        LocalDate today = LocalDate.now();

        // Rule 1 — campaign window
        if (!appConfig.isWithinCampaignPeriod(today)) {
            throw new IllegalStateException(String.format(
                    "Campaign is not active today (%s). Active from %s to %s.",
                    today, appConfig.getCampaignStartDate(), appConfig.getCampaignEndDate()));
        }

        // Rule 2 — agent must exist
        agentService.findById(request.getAgentId());

        // Rule 3 — daily limit
        long dailyCount = rewardRepository.countByAgentIdAndRewardDate(request.getAgentId(), today);
        if (dailyCount >= appConfig.getMaxRewardsPerAgentPerDay()) {
            throw new IllegalStateException(String.format(
                    "Daily limit of %d rewards per agent has been reached.",
                    appConfig.getMaxRewardsPerAgentPerDay()));
        }

        // Rule 5 — SOAP lookup
        Optional<PersonInfo> person = customerLookupService.findFirstByName(request.getCustomerName());
        boolean verified = person.isPresent();
        String customerId = person
                .map(PersonInfo::getSsn)
                .filter(s -> s != null && !s.isBlank())
                .orElseGet(() ->
                        "UNVERIFIED-" + request.getCustomerName()
                                .toUpperCase().replaceAll("[^A-Z0-9]", "-"));

        // Rule 4 — no duplicate
        if (rewardRepository.existsByAgentIdAndCustomerIdAndRewardDate(
                request.getAgentId(), customerId, today)) {
            throw new IllegalStateException("This customer has already been rewarded by this agent today.");
        }

        Reward saved = rewardRepository.save(Reward.builder()
                .agentId(request.getAgentId())
                .customerId(customerId)
                .customerName(request.getCustomerName())
                .rewardDate(today)
                .soapVerified(verified)
                .build());

        log.info("Reward #{} saved: agent={} customer='{}' verified={}",
                saved.getId(), saved.getAgentId(), saved.getCustomerName(), verified);

        return toResponse(saved, dailyCount + 1);
    }

    @Transactional(readOnly = true)
    public List<RewardResponse> findAll() {
        return rewardRepository.findAll().stream()
                .map(r -> toResponse(r, countForDay(r)))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RewardResponse> findByAgent(Long agentId) {
        agentService.findById(agentId);
        return rewardRepository.findByAgentId(agentId).stream()
                .map(r -> toResponse(r, countForDay(r)))
                .collect(Collectors.toList());
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private long countForDay(Reward r) {
        return rewardRepository.countByAgentIdAndRewardDate(r.getAgentId(), r.getRewardDate());
    }

    private RewardResponse toResponse(Reward r, long dailyCount) {
        return RewardResponse.builder()
                .id(r.getId())
                .agentId(r.getAgentId())
                .customerId(r.getCustomerId())
                .customerName(r.getCustomerName())
                .rewardDate(r.getRewardDate())
                .soapVerified(r.isSoapVerified())
                .dailyRewardCount((int) dailyCount)
                .maxDailyLimit(appConfig.getMaxRewardsPerAgentPerDay())
                .build();
    }
}
