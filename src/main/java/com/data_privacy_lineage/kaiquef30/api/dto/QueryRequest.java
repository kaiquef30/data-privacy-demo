package com.data_privacy_lineage.kaiquef30.api.dto;


import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QueryRequest {
    @NotBlank
    private String datasetUrn;
    private String filter;
}
