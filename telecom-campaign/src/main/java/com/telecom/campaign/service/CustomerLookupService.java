package com.telecom.campaign.service;

import com.telecom.campaign.soap.FindPersonClient;
import com.telecom.campaign.soap.model.PersonInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerLookupService {

    private final FindPersonClient findPersonClient;

    /**
     * FindPerson(id) — full Person details by string ID (e.g. "1", "42").
     * Used by GET /api/customers/{id}
     */
    public Optional<PersonInfo> findById(String id) {
        Optional<PersonInfo> result = findPersonClient.findById(id);
        if (result.isEmpty()) {
            log.warn("No person found via SOAP for id: '{}'", id);
        }
        return result;
    }

    /**
     * GetListByName(name) — list of persons matching the name fragment.
     * Returns basic info (ID, Name, SSN, DOB). Use findById() to get full details.
     * Used by GET /api/customers/search?name=Smith and by RewardService.
     */
    public List<PersonInfo> searchByName(String name) {
        return findPersonClient.listByName(name);
    }

    /**
     * Returns the first name match, or empty.
     * Used by RewardService when submitting a reward.
     */
    public Optional<PersonInfo> findFirstByName(String name) {
        List<PersonInfo> results = findPersonClient.listByName(name);
        if (results.isEmpty()) {
            log.warn("No person found via SOAP for name: '{}'", name);
            return Optional.empty();
        }
        return Optional.of(results.get(0));
    }
}
