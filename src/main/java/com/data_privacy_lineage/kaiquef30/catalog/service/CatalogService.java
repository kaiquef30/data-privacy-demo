package com.data_privacy_lineage.kaiquef30.catalog.service;

import com.data_privacy_lineage.kaiquef30.catalog.entity.AccessLog;
import com.data_privacy_lineage.kaiquef30.catalog.entity.ColumnMetadata;
import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.catalog.entity.LineageEdge;
import com.data_privacy_lineage.kaiquef30.catalog.repo.AccessLogRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.ColumnMetadataRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.DatasetRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.LineageEdgeRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private static final int SAMPLE_MAX = 1024;

    private final DatasetRepo datasetRepo;
    private final ColumnMetadataRepo columnRepo;
    private final LineageEdgeRepo lineageRepo;
    private final AccessLogRepo accessLogRepo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Dataset upsertDataset(String namespace, String name, String physicalUrn, String system, String type) {
        return datasetRepo.findByNamespaceAndName(namespace, name).map(ds -> {
            boolean dirty = false;
            if (!Objects.equals(ds.getPhysicalUrn(), physicalUrn)) { ds.setPhysicalUrn(physicalUrn); dirty = true; }
            if (!Objects.equals(ds.getSystem(), system))           { ds.setSystem(system);           dirty = true; }
            if (!Objects.equals(ds.getType(), type))               { ds.setType(type);               dirty = true; }
            return dirty ? datasetRepo.save(ds) : ds;
        }).orElseGet(() ->
                datasetRepo.save(Dataset.builder()
                        .namespace(namespace).name(name)
                        .physicalUrn(physicalUrn).system(system).type(type)
                        .build())
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ColumnMetadata upsertColumn(Dataset dataset, String name, String dataType,
                                       boolean sensitive, String[] tags, String sampleValue) {

        List<String> tagList = tags == null ? List.of() :
                Arrays.stream(tags).filter(Objects::nonNull).map(String::trim)
                        .filter(s -> !s.isEmpty()).distinct().collect(Collectors.toList());

        String safeSample = safeSample(sampleValue);

        var existing = columnRepo.findByDataset_NamespaceAndDataset_Name(dataset.getNamespace(), dataset.getName())
                .stream().filter(c -> c.getName().equals(name)).findFirst().orElse(null);

        if (existing != null) {
            existing.setDataType(dataType);
            existing.setSensitive(sensitive);
            existing.setSensitivityTags(tagList);
            existing.setSampleValue(safeSample);
            existing.setLastSeen(OffsetDateTime.now());
            return columnRepo.save(existing);
        }

        return columnRepo.save(ColumnMetadata.builder()
                .dataset(dataset)
                .name(name)
                .dataType(dataType)
                .sensitive(sensitive)
                .sensitivityTags(tagList)
                .sampleValue(safeSample)
                .lastSeen(OffsetDateTime.now())
                .build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLineage(String ns, String job,
                              String srcDs, String srcCol,
                              String tgtDs, String tgtCol,
                              String tr) {
        lineageRepo.save(LineageEdge.builder()
                .namespace(ns).jobName(job).sourceDataset(srcDs).sourceColumn(srcCol)
                .targetDataset(tgtDs).targetColumn(tgtCol).transformation(tr)
                .eventTime(OffsetDateTime.now()).build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(String user, String purpose, String legal, String urn,
                      String[] cols, String action, String decision) {
        List<String> colList = cols == null ? List.of() :
                Arrays.stream(cols).filter(Objects::nonNull).map(String::trim)
                        .filter(s -> !s.isEmpty()).distinct().toList();

        accessLogRepo.save(AccessLog.builder()
                .userId(user).purpose(purpose).legalBasis(legal).resourceUrn(urn)
                .columns(colList)
                .action(action).decision(decision)
                .createdAt(OffsetDateTime.now()).build());
    }

    private String safeSample(String sv) {
        if (sv == null) return "";
        if (sv.length() <= SAMPLE_MAX) return sv;
        return sv.substring(0, SAMPLE_MAX);
    }
}
