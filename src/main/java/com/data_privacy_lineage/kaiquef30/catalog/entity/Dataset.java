package com.data_privacy_lineage.kaiquef30.catalog.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "dataset", uniqueConstraints = @UniqueConstraint(columnNames = {"name", "namespace"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dataset {

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    private String namespace;
    private String name;
    private String physicalUrn;
    private String system;
    private String type;

}
