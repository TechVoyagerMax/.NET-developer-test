package com.telecom.campaign.csv;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Reads a CSV file and returns each data row as a Map<columnName, value>.
 * Column names are taken from the first (header) row and normalised to lowercase.
 *
 * Expected CSV format for purchase import:
 *   customerId,customerName,purchaseDate,amount,status
 *   555-12-3456,Smith John A,2026-07-15,250.00,SUCCESSFUL
 */
@Component
@Slf4j
public class CsvParser {

    public List<Map<String, String>> parse(InputStream inputStream) throws IOException {
        List<Map<String, String>> records = new ArrayList<>();

        try (CSVReader reader = new CSVReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            String[] headers = null;
            String[] row;

            try {
                while ((row = reader.readNext()) != null) {
                    if (headers == null) {
                        headers = normaliseHeaders(row);
                        continue;
                    }
                    if (isBlankRow(row)) continue;

                    Map<String, String> record = new LinkedHashMap<>();
                    for (int i = 0; i < headers.length && i < row.length; i++) {
                        record.put(headers[i], row[i].trim());
                    }
                    records.add(record);
                }
            } catch (CsvValidationException ex) {
                throw new IOException("CSV format error: " + ex.getMessage(), ex);
            }
        }

        log.info("CSV parsed: {} data rows", records.size());
        return records;
    }

    private String[] normaliseHeaders(String[] raw) {
        String[] normalised = new String[raw.length];
        for (int i = 0; i < raw.length; i++) {
            normalised[i] = raw[i].trim().toLowerCase().replace(" ", "");
        }
        return normalised;
    }

    private boolean isBlankRow(String[] row) {
        for (String cell : row) {
            if (cell != null && !cell.isBlank()) return false;
        }
        return true;
    }
}
