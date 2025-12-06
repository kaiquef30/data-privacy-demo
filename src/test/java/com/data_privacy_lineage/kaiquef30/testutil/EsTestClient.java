package com.data_privacy_lineage.kaiquef30.testutil;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

public class EsTestClient implements AutoCloseable {
    private final RestClient restClient;
    private final RestClientTransport transport;
    public final ElasticsearchClient client;

    public EsTestClient(String host, int port) {
        this.restClient = RestClient.builder(new HttpHost(host, port, "http")).build();
        this.transport = new RestClientTransport(restClient, new JacksonJsonpMapper());
        this.client = new ElasticsearchClient(transport);
    }

    @Override public void close() {
        try { transport.close(); } catch (Exception ignored) {}
        try { restClient.close(); } catch (Exception ignored) {}
    }
}
