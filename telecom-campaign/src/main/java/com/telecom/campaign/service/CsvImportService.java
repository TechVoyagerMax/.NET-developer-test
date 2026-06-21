package com.telecom.campaign.service;

import com.telecom.campaign.api.dto.ImportResultDto;
import com.telecom.campaign.csv.CsvParser;
import com.telecom.campaign.domain.model.PurchaseRecord;
import com.telecom.campaign.domain.repository.PurchaseRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Imports purchase records from a CSV file uploaded one month after the campaign.
 *
 * Expected CSV columns (case-insensitive, spaces stripped):
 *   customerId  — must match Reward.customerId (the customer's SSN)
 *   customerName — optional display name
 *   purchaseDate — ISO format: YYYY-MM-DD
 *   amount       — decimal number
 *   status       — e.g. SUCCESSFUL, FAILED, PENDING
 *
 * Duplicate rows (same customerId + purchaseDate) are silently skipped.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CsvImportService {

    private final CsvParser csvParser;
    private final PurchaseRecordRepository purchaseRecordRepository;

    @Transactional
    public ImportResultDto importCsv(MultipartFile file) {
        List<String> errors = new ArrayList<>();
        int processed = 0, inserted = 0, skipped = 0;

        try {
            List<Map<String, String>> rows = csvParser.parse(file.getInputStream());
            processed = rows.size();

            for (int i = 0; i < rows.size(); i++) {
                Map<String, String> row = rows.get(i);
                int lineNumber = i + 2; // +1 for 1-based, +1 for header row
                try {
                    String customerId  = required(row, "customerid",   lineNumber);
                    String dateStr     = required(row, "purchasedate",  lineNumber);
                    String amountStr   = required(row, "amount",        lineNumber);
                    String status      = required(row, "status",        lineNumber);

                    LocalDate purchaseDate = LocalDate.parse(dateStr);
                    BigDecimal amount = new BigDecimal(amountStr);

                    if (purchaseRecordRepository.existsByCustomerIdAndPurchaseDate(customerId, purchaseDate)) {
                        skipped++;
                        continue;
                    }

                    purchaseRecordRepository.save(PurchaseRecord.builder()
                            .customerId(customerId)
                            .customerName(row.getOrDefault("customername", ""))
                            .purchaseDate(purchaseDate)
                            .amount(amount)
                            .status(status.toUpperCase())
                            .build());

                    inserted++;
                } catch (DateTimeParseException ex) {
                    errors.add("Line " + lineNumber + ": invalid date — expected YYYY-MM-DD");
                } catch (NumberFormatException ex) {
                    errors.add("Line " + lineNumber + ": invalid amount value");
                } catch (IllegalArgumentException ex) {
                    errors.add("Line " + lineNumber + ": " + ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log.error("CSV import aborted: {}", ex.getMessage());
            errors.add("Fatal error: " + ex.getMessage());
        }

        log.info("CSV import complete — processed={} inserted={} skipped={} errors={}",
                processed, inserted, skipped, errors.size());

        return new ImportResultDto(processed, inserted, skipped, errors);
    }

    private String required(Map<String, String> row, String key, int line) {
        String value = row.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("missing required column: " + key);
        }
        return value;
    }
}
