package com.data_privacy_lineage.kaiquef30.catalog.repo;

import com.data_privacy_lineage.kaiquef30.catalog.entity.ColumnMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ColumnMetadataRepo extends JpaRepository<ColumnMetadata, Long> {

    List<ColumnMetadata> findByDatasetId(Long datasetId);

    List<ColumnMetadata> findByDataset_NamespaceAndDataset_Name(String ns, String name);
}
