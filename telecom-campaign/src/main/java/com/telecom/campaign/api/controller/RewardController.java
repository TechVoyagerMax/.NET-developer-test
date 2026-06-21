package com.telecom.campaign.api.controller;

import com.telecom.campaign.api.dto.RewardRequest;
import com.telecom.campaign.api.dto.RewardResponse;
import com.telecom.campaign.service.RewardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Agent reward submission ("the daily form").
 *
 * POST   /api/rewards               — submit a reward for a customer
 * GET    /api/rewards               — list all rewards (any agent)
 * GET    /api/rewards/agent/{id}    — list rewards for a specific agent
 */
@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardService rewardService;

    @PostMapping
    public ResponseEntity<RewardResponse> submit(@Valid @RequestBody RewardRequest request) {
        RewardResponse response = rewardService.submit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<RewardResponse>> getAll() {
        return ResponseEntity.ok(rewardService.findAll());
    }

    @GetMapping("/agent/{agentId}")
    public ResponseEntity<List<RewardResponse>> getByAgent(@PathVariable Long agentId) {
        return ResponseEntity.ok(rewardService.findByAgent(agentId));
    }
}
