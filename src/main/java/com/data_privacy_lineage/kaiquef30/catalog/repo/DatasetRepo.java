package com.data_privacy_lineage.kaiquef30.catalog.repo;

import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DatasetRepo extends JpaRepository<Dataset, Long> {
    Optional<Dataset> findByNamespaceAndName(String ns, String name);
}
