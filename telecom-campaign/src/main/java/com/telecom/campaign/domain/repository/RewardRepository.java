package com.telecom.campaign.domain.repository;

import com.telecom.campaign.domain.model.Reward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface RewardRepository extends JpaRepository<Reward, Long> {

    /** Used to enforce the 5-per-agent-per-day limit */
    long countByAgentIdAndRewardDate(Long agentId, LocalDate rewardDate);

    /** Prevents rewarding the same customer twice by the same agent on the same day */
    boolean existsByAgentIdAndCustomerIdAndRewardDate(Long agentId, String customerId, LocalDate rewardDate);

    List<Reward> findByAgentId(Long agentId);

    List<Reward> findByRewardDateBetween(LocalDate startDate, LocalDate endDate);

    List<Reward> findByCustomerId(String customerId);
}
