package com.telecom.campaign.service;

import com.telecom.campaign.api.dto.CampaignResultDto;
import com.telecom.campaign.domain.model.PurchaseRecord;
import com.telecom.campaign.domain.model.Reward;
import com.telecom.campaign.domain.repository.PurchaseRecordRepository;
import com.telecom.campaign.domain.repository.RewardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Merges the campaign reward data with the CSV-imported purchase records.
 *
 * Merge key: Reward.customerId == PurchaseRecord.customerId (both store the SSN).
 * A customer is considered "purchased" when their PurchaseRecord.status == "SUCCESSFUL".
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final RewardRepository rewardRepository;
    private final PurchaseRecordRepository purchaseRecordRepository;

    @Transactional(readOnly = true)
    public List<CampaignResultDto> getCampaignResults() {
        List<Reward> rewards = rewardRepository.findAll();

        // Build a lookup map once to avoid N+1 queries
        Map<String, PurchaseRecord> purchaseByCustomerId = purchaseRecordRepository.findAll()
                .stream()
                .collect(Collectors.toMap(
                        PurchaseRecord::getCustomerId,
                        p -> p,
                        (existing, duplicate) -> existing   // keep first on rare duplicates
                ));

        return rewards.stream().map(reward -> {
            PurchaseRecord purchase = purchaseByCustomerId.get(reward.getCustomerId());
            boolean purchased = purchase != null && "SUCCESSFUL".equalsIgnoreCase(purchase.getStatus());

            return CampaignResultDto.builder()
                    .rewardId(reward.getId())
                    .agentId(reward.getAgentId())
                    .customerId(reward.getCustomerId())
                    .customerName(reward.getCustomerName())
                    .rewardDate(reward.getRewardDate())
                    .soapVerified(reward.isSoapVerified())
                    .purchased(purchased)
                    .purchaseAmount(Optional.ofNullable(purchase).map(PurchaseRecord::getAmount).orElse(null))
                    .purchaseDate(Optional.ofNullable(purchase).map(PurchaseRecord::getPurchaseDate).orElse(null))
                    .purchaseStatus(purchase != null ? purchase.getStatus() : "NO_PURCHASE_RECORD")
                    .build();
        }).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CampaignResultDto.Summary getSummary() {
        List<CampaignResultDto> results = getCampaignResults();
        long total = results.size();
        long purchased = results.stream().filter(CampaignResultDto::isPurchased).count();
        return new CampaignResultDto.Summary(total, purchased, total - purchased);
    }
}
