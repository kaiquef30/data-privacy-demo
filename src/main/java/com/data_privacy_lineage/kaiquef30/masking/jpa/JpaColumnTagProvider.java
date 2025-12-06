package com.data_privacy_lineage.kaiquef30.masking.jpa;

import com.data_privacy_lineage.kaiquef30.catalog.entity.ColumnMetadata;
import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.masking.ColumnTagProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

interface DatasetRepository extends JpaRepository<Dataset, Long> {
    Optional<Dataset> findByNamespaceAndName(String namespace, String name);
}

interface ColumnMetadataRepository extends JpaRepository<ColumnMetadata, Long> {
    Optional<ColumnMetadata> findByDatasetIdAndNameIgnoreCase(Long datasetId, String name);

}

@Component
public class JpaColumnTagProvider implements ColumnTagProvider {

    private final DatasetRepository datasetRepo;
    private final ColumnMetadataRepository columnRepo;

    public JpaColumnTagProvider(DatasetRepository datasetRepo,
                                ColumnMetadataRepository columnRepo) {
        this.datasetRepo = datasetRepo;
        this.columnRepo = columnRepo;
    }

    @Override
    public List<String> tagsFor(String datasetUrn, String columnName) {
        String[] parts = datasetUrn.split("\\.", 3);
        if (parts.length < 3) return Collections.emptyList();

        String namespace = parts[0] + "." + parts[1];
        String name = parts[2];

        return datasetRepo.findByNamespaceAndName(namespace, name)
                .flatMap(ds -> columnRepo.findByDatasetIdAndNameIgnoreCase(ds.getId(), columnName))
                .map(this::extractTags)
                .orElse(Collections.emptyList());
    }

    private List<String> extractTags(ColumnMetadata cm) {
        if (cm == null) return Collections.emptyList();

        Object raw = cm.getSensitivityTags();
        if (raw == null) return Collections.emptyList();

        if (raw instanceof List<?> l) {
            return l.stream().map(String::valueOf).collect(Collectors.toList());
        }

        if (raw instanceof Set<?> s) {
            return s.stream().map(String::valueOf).collect(Collectors.toList());
        }

        if (raw instanceof String str) {
            if (str.isBlank()) return Collections.emptyList();
            if (str.contains(","))
                return Arrays.stream(str.split(","))
                        .map(String::trim)
                        .filter(t -> !t.isEmpty())
                        .collect(Collectors.toList());
            return List.of(str.trim());
        }

        return Collections.emptyList();
    }
}
