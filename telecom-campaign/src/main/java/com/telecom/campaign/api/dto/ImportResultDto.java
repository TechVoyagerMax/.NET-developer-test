package com.telecom.campaign.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImportResultDto {

    private int totalProcessed;
    private int inserted;
    private int skipped;
    private List<String> errors;
}
