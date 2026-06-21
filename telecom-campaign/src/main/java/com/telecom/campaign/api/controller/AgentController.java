package com.telecom.campaign.api.controller;

import com.telecom.campaign.api.dto.AgentRequest;
import com.telecom.campaign.domain.model.Agent;
import com.telecom.campaign.service.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Manages agents (company employees who submit reward forms).
 *
 * POST   /api/agents         — register a new agent
 * GET    /api/agents         — list all agents
 * GET    /api/agents/{id}    — get one agent
 */
@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @PostMapping
    public ResponseEntity<Agent> create(@Valid @RequestBody AgentRequest request) {
        Agent agent = agentService.create(request.getName(), request.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(agent);
    }

    @GetMapping
    public ResponseEntity<List<Agent>> getAll() {
        return ResponseEntity.ok(agentService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Agent> getById(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.findById(id));
    }
}
