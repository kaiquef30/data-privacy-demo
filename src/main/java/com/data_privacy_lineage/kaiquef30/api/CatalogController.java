package com.data_privacy_lineage.kaiquef30.api;

import com.data_privacy_lineage.kaiquef30.api.dto.ColumnDTO;
import com.data_privacy_lineage.kaiquef30.api.dto.DatasetDTO;
import com.data_privacy_lineage.kaiquef30.catalog.repo.ColumnMetadataRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.DatasetRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final DatasetRepo datasetRepo;
    private final ColumnMetadataRepo columnRepo;

    @GetMapping("/datasets")
    public List<DatasetDTO> datasets() {
        return datasetRepo.findAll()
                .stream()
                .map(DatasetDTO::from)
                .toList();
    }

    @GetMapping(path = "/datasets/{ns}/{name:.+}/columns", produces = "application/json")
    public List<ColumnDTO> columns(@PathVariable String ns, @PathVariable String name) {
        return columnRepo.findByDataset_NamespaceAndDataset_Name(ns, name)
                .stream()
                .map(ColumnDTO::from)
                .toList();
    }
}
