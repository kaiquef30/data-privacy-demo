package com.data_privacy_lineage.kaiquef30.api.dto;

import com.data_privacy_lineage.kaiquef30.catalog.entity.ColumnMetadata;
import java.time.OffsetDateTime;
import java.util.List;

public record ColumnDTO(
        String name,
        String dataType,
        boolean sensitive,
        List<String> sensitivityTags,
        String sampleValue,
        OffsetDateTime lastSeen
) {
    public static ColumnDTO from(ColumnMetadata c) {
        return new ColumnDTO(
                c.getName(),
                c.getDataType(),
                c.isSensitive(),
                List.copyOf(c.getSensitivityTags()),
                c.getSampleValue(),
                c.getLastSeen()
        );
    }
}
