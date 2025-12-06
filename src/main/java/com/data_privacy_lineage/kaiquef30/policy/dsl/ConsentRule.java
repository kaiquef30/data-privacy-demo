package com.data_privacy_lineage.kaiquef30.policy.dsl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data @JsonIgnoreProperties(ignoreUnknown = true)
public class ConsentRule {

    private String name;
    private String decision;
    private Condition when;

    @Data public static class Condition {
        private List<Condition> any;
        private List<Condition> all;
        private Map<String, String> attributes;
    }
}