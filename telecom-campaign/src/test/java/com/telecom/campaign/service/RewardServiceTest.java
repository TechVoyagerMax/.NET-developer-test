package com.telecom.campaign.service;

import com.telecom.campaign.api.dto.RewardRequest;
import com.telecom.campaign.config.AppConfig;
import com.telecom.campaign.domain.model.Agent;
import com.telecom.campaign.domain.model.Reward;
import com.telecom.campaign.domain.repository.RewardRepository;
import com.telecom.campaign.soap.model.PersonInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RewardServiceTest {

    @Mock private RewardRepository rewardRepository;
    @Mock private AgentService agentService;
    @Mock private CustomerLookupService customerLookupService;
    @Mock private AppConfig appConfig;

    @InjectMocks
    private RewardService rewardService;

    private RewardRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new RewardRequest();
        validRequest.setAgentId(1L);
        validRequest.setCustomerName("Smith, John");
    }

    @Test
    void shouldSaveRewardWhenAllRulesPass() {
        // arrange
        Agent agent = Agent.builder().id(1L).name("Agent A").email("a@test.com").build();
        PersonInfo person = new PersonInfo();
        person.setName("Smith, John");
        person.setSsn("555-12-3456");

        when(appConfig.isWithinCampaignPeriod(any())).thenReturn(true);
        when(appConfig.getMaxRewardsPerAgentPerDay()).thenReturn(5);
        when(agentService.findById(1L)).thenReturn(agent);
        when(rewardRepository.countByAgentIdAndRewardDate(eq(1L), any())).thenReturn(2L);
        when(customerLookupService.findFirstByName("Smith, John")).thenReturn(Optional.of(person));
        when(rewardRepository.existsByAgentIdAndCustomerIdAndRewardDate(anyLong(), anyString(), any()))
                .thenReturn(false);
        when(rewardRepository.save(any())).thenAnswer(inv -> {
            Reward r = inv.getArgument(0);
            return Reward.builder()
                    .id(99L).agentId(r.getAgentId()).customerId(r.getCustomerId())
                    .customerName(r.getCustomerName()).rewardDate(r.getRewardDate())
                    .soapVerified(r.isSoapVerified()).build();
        });

        // act
        var response = rewardService.submit(validRequest);

        // assert
        assertThat(response.getId()).isEqualTo(99L);
        assertThat(response.getCustomerId()).isEqualTo("555-12-3456");
        assertThat(response.isSoapVerified()).isTrue();
        assertThat(response.getDailyRewardCount()).isEqualTo(3);
        verify(rewardRepository).save(any());
    }

    @Test
    void shouldThrowWhenDailyLimitReached() {
        Agent agent = Agent.builder().id(1L).name("Agent A").email("a@test.com").build();

        when(appConfig.isWithinCampaignPeriod(any())).thenReturn(true);
        when(appConfig.getMaxRewardsPerAgentPerDay()).thenReturn(5);
        when(agentService.findById(1L)).thenReturn(agent);
        when(rewardRepository.countByAgentIdAndRewardDate(eq(1L), any())).thenReturn(5L);

        assertThatThrownBy(() -> rewardService.submit(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Daily limit");

        verify(rewardRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenOutsideCampaignPeriod() {
        when(appConfig.isWithinCampaignPeriod(any())).thenReturn(false);
        when(appConfig.getCampaignStartDate()).thenReturn(LocalDate.of(2026, 6, 16));
        when(appConfig.getCampaignEndDate()).thenReturn(LocalDate.of(2026, 6, 22));

        assertThatThrownBy(() -> rewardService.submit(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Campaign is not active");

        verify(rewardRepository, never()).save(any());
    }

    @Test
    void shouldProceedWithUnverifiedIdWhenSoapFails() {
        Agent agent = Agent.builder().id(1L).name("Agent A").email("a@test.com").build();

        when(appConfig.isWithinCampaignPeriod(any())).thenReturn(true);
        when(appConfig.getMaxRewardsPerAgentPerDay()).thenReturn(5);
        when(agentService.findById(1L)).thenReturn(agent);
        when(rewardRepository.countByAgentIdAndRewardDate(eq(1L), any())).thenReturn(0L);
        when(customerLookupService.findFirstByName("Smith, John")).thenReturn(Optional.empty());
        when(rewardRepository.existsByAgentIdAndCustomerIdAndRewardDate(anyLong(), anyString(), any()))
                .thenReturn(false);
        when(rewardRepository.save(any())).thenAnswer(inv -> {
            Reward r = inv.getArgument(0);
            return Reward.builder().id(1L).agentId(r.getAgentId()).customerId(r.getCustomerId())
                    .customerName(r.getCustomerName()).rewardDate(r.getRewardDate())
                    .soapVerified(r.isSoapVerified()).build();
        });

        var response = rewardService.submit(validRequest);

        assertThat(response.isSoapVerified()).isFalse();
        assertThat(response.getCustomerId()).startsWith("UNVERIFIED-");
        verify(rewardRepository).save(any());
    }

    @Test
    void shouldThrowWhenCustomerAlreadyRewardedToday() {
        Agent agent = Agent.builder().id(1L).name("Agent A").email("a@test.com").build();
        PersonInfo person = new PersonInfo();
        person.setSsn("555-12-3456");

        when(appConfig.isWithinCampaignPeriod(any())).thenReturn(true);
        when(appConfig.getMaxRewardsPerAgentPerDay()).thenReturn(5);
        when(agentService.findById(1L)).thenReturn(agent);
        when(rewardRepository.countByAgentIdAndRewardDate(eq(1L), any())).thenReturn(1L);
        when(customerLookupService.findFirstByName("Smith, John")).thenReturn(Optional.of(person));
        when(rewardRepository.existsByAgentIdAndCustomerIdAndRewardDate(anyLong(), anyString(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> rewardService.submit(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already been rewarded");

        verify(rewardRepository, never()).save(any());
    }
}
