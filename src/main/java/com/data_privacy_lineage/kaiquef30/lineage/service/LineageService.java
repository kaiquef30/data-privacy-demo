package com.data_privacy_lineage.kaiquef30.lineage.service;

import com.data_privacy_lineage.kaiquef30.catalog.service.CatalogService;
import com.data_privacy_lineage.kaiquef30.lineage.dto.OpenLineageEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LineageService {

    @Value("${lineage.marquez.enabled:true}")
    private boolean enabled;

    @Value("${lineage.marquez.base-url:http://localhost:5000}")
    private String baseUrl;

    private final CatalogService catalog;
    private final RestTemplate rest = new RestTemplate();

    public void emitAndStore(String datasetNamespace, String jobName,
                             String srcDataset, String srcColumn,
                             String tgtDataset, String tgtColumn,
                             String transformation) {

        catalog.recordLineage(datasetNamespace, jobName, srcDataset, srcColumn, tgtDataset, tgtColumn, transformation);

        if (!enabled) return;

        OpenLineageEvent ev = OpenLineageEvent.builder()
                .eventType("COMPLETE")
                .eventTime(OffsetDateTime.now())
                .producer("kaiquef30")
                .job(OpenLineageEvent.Job.builder()
                        .name(jobName)
                        .facets(Map.of("transform", Map.of(
                                "source", Map.of("dataset", srcDataset, "field", srcColumn),
                                "target", Map.of("dataset", tgtDataset, "field", tgtColumn),
                                "transformation", transformation
                        )))
                        .build())
                .inputs(List.of(OpenLineageEvent.DatasetRef.builder().namespace(datasetNamespace).name(srcDataset).build()))
                .outputs(List.of(OpenLineageEvent.DatasetRef.builder().namespace(datasetNamespace).name(tgtDataset).build()))
                .build();

        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        rest.postForEntity(baseUrl + "/api/v1/lineage", new HttpEntity<>(ev, h), String.class);
    }
}
