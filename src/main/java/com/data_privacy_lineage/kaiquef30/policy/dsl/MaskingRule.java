package com.data_privacy_lineage.kaiquef30.policy.dsl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MaskingRule {
    private String name;
    private When when;
    private Then then;

    @Data public static class When {
        private Resource resource;
        private Map<String, String> attributes;
    }

    @Data public static class Resource {
        private String dataset;
        private String column;
    }

    @Data public static class Then {
        private String action;
        private Map<String, String> config;
    }
}