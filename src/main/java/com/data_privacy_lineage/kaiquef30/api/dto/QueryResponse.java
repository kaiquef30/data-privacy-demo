package com.data_privacy_lineage.kaiquef30.api.dto;

import com.data_privacy_lineage.kaiquef30.common.annotations.SensitiveField;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data @AllArgsConstructor
public class QueryResponse {

    private String id;

    @SensitiveField(column="email")
    private String email;

    @SensitiveField(column="phone")
    private String phone;

    private String name;
}
