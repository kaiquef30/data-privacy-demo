package com.data_privacy_lineage.kaiquef30.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity @Table(name="lineage_edge")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineageEdge {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    private String namespace;
    private String jobName;
    private String sourceDataset;
    private String sourceColumn;
    private String targetDataset;
    private String targetColumn;
    private String transformation;
    private OffsetDateTime eventTime;
}