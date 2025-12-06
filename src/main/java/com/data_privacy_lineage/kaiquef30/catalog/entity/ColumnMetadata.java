package com.data_privacy_lineage.kaiquef30.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "column_metadata")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ColumnMetadata {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id")
    @ToString.Exclude
    private Dataset dataset;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String dataType;

    @Column(name = "is_sensitive", nullable = false)
    private boolean sensitive;

    @ElementCollection
    @CollectionTable(name = "column_metadata_tags",
            joinColumns = @JoinColumn(name = "column_metadata_id"))
    @Column(name = "tag", nullable = false)
    @Builder.Default
    private List<String> sensitivityTags = new ArrayList<>();

    @Column(columnDefinition = "text")
    private String sampleValue;

    private OffsetDateTime lastSeen;
}
