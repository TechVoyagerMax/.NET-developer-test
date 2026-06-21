package com.telecom.campaign.service;

import com.telecom.campaign.domain.model.Agent;
import com.telecom.campaign.domain.repository.AgentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentRepository agentRepository;

    @Transactional
    public Agent create(String name, String email) {
        if (agentRepository.existsByEmail(email)) {
            throw new IllegalStateException("Agent with email '" + email + "' already exists");
        }
        return agentRepository.save(
                Agent.builder().name(name).email(email).build()
        );
    }

    public Agent findById(Long id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found: " + id));
    }

    public List<Agent> findAll() {
        return agentRepository.findAll();
    }
}
