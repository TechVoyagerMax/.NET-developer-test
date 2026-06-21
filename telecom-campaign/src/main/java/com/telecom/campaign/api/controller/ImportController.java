package com.telecom.campaign.api.controller;

import com.telecom.campaign.api.dto.ImportResultDto;
import com.telecom.campaign.service.CsvImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Accepts the monthly CSV purchase report and imports it into the database.
 *
 * POST /api/imports/csv   — multipart/form-data, field name "file"
 */
@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
public class ImportController {

    private final CsvImportService csvImportService;

    @PostMapping("/csv")
    public ResponseEntity<ImportResultDto> importCsv(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(csvImportService.importCsv(file));
    }
}
