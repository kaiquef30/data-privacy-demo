package com.data_privacy_lineage.kaiquef30.lineage.dto;


import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data @Builder
public class OpenLineageEvent {

    private String eventType;
    private OffsetDateTime eventTime;
    private String producer;
    private String namespace;
    private Run run;
    private Job job;
    private List<DatasetRef> inputs;
    private List<DatasetRef> outputs;

    @Data
    @Builder
    public static class Run {
        private Map<String,Object> facets;
    }

    @Data
    @Builder
    public static class Job {
        private String name;
        private Map<String,Object> facets;
    }

    @Data
    @Builder
    public static class DatasetRef {
        private String namespace; private String name; private Map<String,Object> facets;
    }
}