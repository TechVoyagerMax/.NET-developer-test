package com.telecom.campaign.api.controller;

import com.telecom.campaign.service.CustomerLookupService;
import com.telecom.campaign.soap.model.PersonInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GET /api/customers/{id}        — get full Person details by ID (calls SOAP FindPerson)
 * GET /api/customers/search?name — list persons matching a name (calls SOAP GetListByName)
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerLookupService customerLookupService;

    @GetMapping("/{id}")
    public ResponseEntity<PersonInfo> getById(@PathVariable String id) {
        return customerLookupService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<List<PersonInfo>> search(@RequestParam String name) {
        return ResponseEntity.ok(customerLookupService.searchByName(name));
    }
}
