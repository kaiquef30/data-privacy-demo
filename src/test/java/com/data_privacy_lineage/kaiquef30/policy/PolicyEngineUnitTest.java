package com.data_privacy_lineage.kaiquef30.policy;

import com.data_privacy_lineage.kaiquef30.common.security.RequestContext;
import com.data_privacy_lineage.kaiquef30.policy.dsl.PolicyLoader;
import com.data_privacy_lineage.kaiquef30.policy.engine.AbacEvaluator;
import com.data_privacy_lineage.kaiquef30.policy.engine.PolicyEngine;
import com.data_privacy_lineage.kaiquef30.policy.model.MaskingAction;
import com.data_privacy_lineage.kaiquef30.policy.engine.MaskingDecision;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PolicyEngineUnitTest {

    private PolicyEngine buildEngine() {
        ObjectMapper yaml = new ObjectMapper(new YAMLFactory());
        yaml.findAndRegisterModules();
        PolicyLoader loader = new PolicyLoader(yaml);
        loader.load();
        AbacEvaluator abac = new AbacEvaluator(loader);
        return new PolicyEngine(loader, abac);
    }

    @Test
    void whenConsentDenied_thenNullify() {
        var engine = buildEngine();
        var ctx = new RequestContext("u1","analytics","legit_interest", false);
        MaskingDecision d = engine.decide("ns.acme.analytics.customers", "email", ctx);
        assertEquals(MaskingAction.NULLIFY, d.action());
    }

    @Test
    void whenAllowedAndRuleMatches_thenRedact() {
        var engine = buildEngine();
        var ctx = new RequestContext("u1","analytics","legit_interest", true);
        MaskingDecision d = engine.decide("ns.acme.analytics.customers", "email", ctx);
        assertEquals(MaskingAction.REDACT, d.action());
        assertTrue(d.config().containsKey("pattern"));
    }

    @Test
    void whenAllowedAndNoRule_thenAllow() {
        var engine = buildEngine();
        var ctx = new RequestContext("u1","analytics","legit_interest", true);
        MaskingDecision d = engine.decide("ns.acme.analytics.customers", "non_sensitive_col", ctx);
        assertEquals(MaskingAction.ALLOW, d.action());
    }
}
