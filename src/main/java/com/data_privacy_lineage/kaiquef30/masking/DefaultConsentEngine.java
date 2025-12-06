package com.data_privacy_lineage.kaiquef30.masking;

import com.data_privacy_lineage.kaiquef30.policy.dsl.ConsentRule;
import com.data_privacy_lineage.kaiquef30.policy.dsl.PolicyLoader;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

@Component
public class DefaultConsentEngine implements ConsentEngine {

    private final PolicyLoader loader;

    public DefaultConsentEngine(PolicyLoader loader) {
        this.loader = loader;
    }

    @Override
    public ConsentDecision evaluate(ColumnRef column, java.util.List<String> tags, Map<String,String> attributes) {
        for (ConsentRule r : loader.getConsentRules()) {
            if (matches(r.getWhen(), attributes)) {
                return "ALLOW".equalsIgnoreCase(r.getDecision()) ? ConsentDecision.ALLOW : ConsentDecision.DENY;
            }
        }
        return ConsentDecision.UNKNOWN;
    }

    private boolean matches(ConsentRule.Condition c, Map<String,String> attrs) {
        if (c == null) return true;
        if (c.getAttributes() != null) {
            for (var e : c.getAttributes().entrySet()) {
                String val = attrs.getOrDefault(e.getKey(), "");
                if (!Pattern.compile(e.getValue()).matcher(val).matches()) return false;
            }
        }
        if (c.getAll() != null && !c.getAll().isEmpty()) {
            for (var sub : c.getAll()) if (!matches(sub, attrs)) return false;
        }
        if (c.getAny() != null && !c.getAny().isEmpty()) {
            boolean ok = false;
            for (var sub : c.getAny()) ok |= matches(sub, attrs);
            if (!ok) return false;
        }
        return true;
    }
}
