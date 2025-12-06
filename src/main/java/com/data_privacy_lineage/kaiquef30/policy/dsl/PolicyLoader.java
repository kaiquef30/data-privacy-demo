package com.data_privacy_lineage.kaiquef30.policy.dsl;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PolicyLoader {

    private final ObjectMapper yaml;

    @Getter
    private final List<MaskingRule> maskingRules = new ArrayList<>();
    @Getter
    private final List<ConsentRule> consentRules = new ArrayList<>();

    public PolicyLoader(@Qualifier("yamlMapper") ObjectMapper yaml) {
        this.yaml = yaml;
    }

    @PostConstruct
    public void load() {
        maskingRules.clear();
        consentRules.clear();
        var resolver = new PathMatchingResourcePatternResolver();
        try {
            Resource mr = resolver.getResource("classpath:policies/masking-rules.yml");
            if (mr.exists()) {
                PolicyBundle mrb = yaml.readValue(mr.getInputStream(), PolicyBundle.class);
                if (mrb.getMasking() != null) maskingRules.addAll(mrb.getMasking());
            }
            Resource cr = resolver.getResource("classpath:policies/consent-rules.yml");
            if (cr.exists()) {
                PolicyBundle crb = yaml.readValue(cr.getInputStream(), PolicyBundle.class);
                if (crb.getConsent() != null) consentRules.addAll(crb.getConsent());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load policies", e);
        }
    }
}
