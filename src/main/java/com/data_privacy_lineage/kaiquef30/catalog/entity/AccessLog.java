package com.data_privacy_lineage.kaiquef30.catalog.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "access_log")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AccessLog {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;
    private String purpose;
    private String legalBasis;

    private String resourceUrn;

    @ElementCollection
    @CollectionTable(name = "access_log_columns",
            joinColumns = @JoinColumn(name = "access_log_id"))
    @Column(name = "column_name", nullable = false)
    @Builder.Default
    private List<String> columns = new ArrayList<>();

    private String action;
    private String decision;

    private OffsetDateTime createdAt;
}
