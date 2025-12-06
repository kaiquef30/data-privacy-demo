package com.data_privacy_lineage.kaiquef30.api.dto;

import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;


public record DatasetDTO(
        String namespace,
        String name,
        String system,
        String type,
        String physicalUrn
) {
    public static DatasetDTO from(Dataset d) {
        if (d == null) {
            return null;
        }
        return new DatasetDTO(
                d.getNamespace(),
                d.getName(),
                d.getSystem(),
                d.getType(),
                d.getPhysicalUrn()
        );
    }
}
