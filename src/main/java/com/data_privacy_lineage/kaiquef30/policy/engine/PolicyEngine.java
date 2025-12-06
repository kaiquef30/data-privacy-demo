package com.data_privacy_lineage.kaiquef30.policy.engine;

import com.data_privacy_lineage.kaiquef30.common.security.RequestContext;
import com.data_privacy_lineage.kaiquef30.policy.dsl.MaskingRule;
import com.data_privacy_lineage.kaiquef30.policy.dsl.PolicyLoader;
import com.data_privacy_lineage.kaiquef30.policy.model.MaskingAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class PolicyEngine {

    private final PolicyLoader loader;
    private final AbacEvaluator abac;

    public MaskingDecision decide(String datasetUrn, String column, RequestContext ctx) {
        if (!abac.isAllowed(ctx)) {
            return MaskingDecision.of(MaskingAction.NULLIFY, java.util.Map.of());
        }
        for (var r : loader.getMaskingRules()) {
            if (abac.matches(r, datasetUrn, column, ctx)) {
                var action = MaskingAction.valueOf(r.getThen().getAction().toUpperCase());
                return MaskingDecision.of(action, r.getThen().getConfig());
            }
        }
        return MaskingDecision.of(MaskingAction.ALLOW, java.util.Map.of());
    }

}
