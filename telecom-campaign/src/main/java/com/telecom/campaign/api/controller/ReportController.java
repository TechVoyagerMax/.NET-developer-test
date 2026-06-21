package com.telecom.campaign.api.controller;

import com.telecom.campaign.api.dto.CampaignResultDto;
import com.telecom.campaign.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Exposes the merged campaign report for CRM consumption.
 *
 * GET /api/reports/campaign          — full per-customer result list
 * GET /api/reports/campaign/summary  — aggregate totals
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/campaign")
    public ResponseEntity<List<CampaignResultDto>> getCampaignResults() {
        return ResponseEntity.ok(reportService.getCampaignResults());
    }

    @GetMapping("/campaign/summary")
    public ResponseEntity<CampaignResultDto.Summary> getSummary() {
        return ResponseEntity.ok(reportService.getSummary());
    }
}
