package com.data_privacy_lineage.kaiquef30.policy.engine;

import com.data_privacy_lineage.kaiquef30.common.security.RequestContext;
import com.data_privacy_lineage.kaiquef30.policy.dsl.ConsentRule;
import com.data_privacy_lineage.kaiquef30.policy.dsl.MaskingRule;
import com.data_privacy_lineage.kaiquef30.policy.dsl.PolicyLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class AbacEvaluator {
    private final PolicyLoader loader;

    public boolean isAllowed(RequestContext ctx) {
        Map<String,String> attrs = Map.of(
                "purpose", ctx.purpose(),
                "legalBasis", ctx.legalBasis(),
                "consentGranted", String.valueOf(ctx.consentGranted()),
                "userId", ctx.userId()
        );
        for (ConsentRule r : loader.getConsentRules()) {
            if (matchesConsent(r.getWhen(), attrs)) {
                return "ALLOW".equalsIgnoreCase(r.getDecision());
            }
        }
        return false;
    }

    private static String shortName(String urn) {
        if (urn == null) return "";
        String[] parts = urn.split("\\.");
        return parts.length == 0 ? urn : parts[parts.length - 1];
    }

    private static boolean reFind(String regex, String value) {
        if (regex == null || regex.isBlank()) return true;
        return java.util.regex.Pattern.compile(regex)
                .matcher(value == null ? "" : value)
                .find();
    }

    public boolean matches(MaskingRule rule, String datasetUrn, String column, RequestContext ctx) {
        var when = rule.getWhen();

        boolean dsOk = when.getResource() == null
                || reFind(when.getResource().getDataset(), datasetUrn)
                || reFind(when.getResource().getDataset(), shortName(datasetUrn));

        boolean colOk = when.getResource() == null
                || reFind(when.getResource().getColumn(), column);

        boolean attrsOk = true;
        if (when.getAttributes() != null) {
            for (var e : when.getAttributes().entrySet()) {
                String key = e.getKey();
                String expected = e.getValue();
                String val = switch (key) {
                    case "purpose" -> ctx.purpose();
                    case "legalBasis" -> ctx.legalBasis();
                    case "consentGranted" -> String.valueOf(ctx.consentGranted());
                    case "userId" -> ctx.userId();
                    default -> "";
                };
                if (!java.util.regex.Pattern.compile(expected)
                        .matcher(val == null ? "" : val).matches()) {
                    attrsOk = false; break;
                }
            }
        }
        return dsOk && colOk && attrsOk;
    }

    private boolean matchesConsent(ConsentRule.Condition c, Map<String,String> attrs) {
        if (c == null) return true;
        if (c.getAttributes() != null && !c.getAttributes().isEmpty()) {
            for (var e : c.getAttributes().entrySet()) {
                if (!Pattern.compile(e.getValue())
                        .matcher(attrs.getOrDefault(e.getKey(), ""))
                        .matches()) return false;
            }
        }
        if (c.getAll() != null && !c.getAll().isEmpty()) {
            for (var sub : c.getAll()) if (!matchesConsent(sub, attrs)) return false;
        }
        if (c.getAny() != null && !c.getAny().isEmpty()) {
            boolean ok = false;
            for (var sub : c.getAny()) ok |= matchesConsent(sub, attrs);
            if (!ok) return false;
        }
        return true;
    }

    private String safe(String s) { return s == null ? ".*" : s; }
}
