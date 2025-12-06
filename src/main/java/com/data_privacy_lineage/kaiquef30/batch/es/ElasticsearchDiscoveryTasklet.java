package com.data_privacy_lineage.kaiquef30.batch.es;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.catalog.service.CatalogService;
import com.data_privacy_lineage.kaiquef30.common.util.SamplingUtil;
import lombok.RequiredArgsConstructor;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ElasticsearchDiscoveryTasklet implements Tasklet {

    private final CatalogService catalog;

    @Value("${connectors.elastic.enabled:false}") private boolean enabled;
    @Value("${connectors.elastic.host:http://localhost:9200}") private String host;
    @Value("#{'${connectors.elastic.indexPatterns:customers-*}'.split(',')}")
    private java.util.List<String> indexPatterns;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        if (!enabled) return RepeatStatus.FINISHED;

        RestClient rc = RestClient.builder(HttpHost.create(host)).build();
        RestClientTransport transport = new RestClientTransport(rc, new JacksonJsonpMapper());
        ElasticsearchClient es = new ElasticsearchClient(transport);

        for (String pattern : indexPatterns) {
            SearchRequest req = SearchRequest.of(b -> b
                    .index(pattern)
                    .size(1)
                    .query(q -> q.matchAll(m -> m)));

            SearchResponse<Map> rsp = es.search(req, Map.class);
            rsp.hits().hits().forEach(hit -> {
                String index = hit.index();
                Dataset ds = catalog.upsertDataset("elastic", index, host + "/" + index, "elasticsearch", "index");
                Map<String,Object> src = hit.source();
                if (src != null) {
                    src.forEach((k,v) -> {
                        String sv = String.valueOf(v);
                        var tags = SamplingUtil.classify(sv);
                        catalog.upsertColumn(ds, k, "text",
                                !tags.isEmpty(), tags.toArray(String[]::new),
                                sv.substring(0, Math.min(64, sv.length())));
                    });
                }
            });
        }
        transport.close();
        rc.close();
        return RepeatStatus.FINISHED;
    }
}
