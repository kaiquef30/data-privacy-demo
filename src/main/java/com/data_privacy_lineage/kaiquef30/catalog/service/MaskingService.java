package com.data_privacy_lineage.kaiquef30.catalog.service;

import com.data_privacy_lineage.kaiquef30.masking.strategy.HashMasking;
import com.data_privacy_lineage.kaiquef30.masking.strategy.MaskingStrategy;
import com.data_privacy_lineage.kaiquef30.masking.strategy.NullifyMasking;
import com.data_privacy_lineage.kaiquef30.masking.strategy.RedactMasking;
import com.data_privacy_lineage.kaiquef30.masking.strategy.TokenizeMasking;
import com.data_privacy_lineage.kaiquef30.policy.engine.MaskingDecision;
import com.data_privacy_lineage.kaiquef30.policy.model.MaskingAction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.regex.Pattern;


@Service
public class MaskingService {

    @Value("${masking.tokenization.secret}")
    private String tokSecret;

    @Value("${masking.tokenization.salt}")
    private String tokSalt;

    public Object apply(MaskingDecision decision, Object value) {
        if (decision == null) return value;
        if (value == null) return null;

        final Map<String, String> cfg = decision.config() == null ? Map.of() : decision.config();
        final MaskingAction action = decision.action();

        switch (action) {
            case ALLOW:
                return value;

            case NULLIFY:
                return new NullifyMasking().mask(value);

            case HASH:
                return new HashMasking(cfg.getOrDefault("algorithm", "HmacSHA256"), tokSecret, tokSalt).mask(value);

            case TOKENIZE:
                return new TokenizeMasking(tokSecret, tokSalt).mask(value);

            case REDACT: {
                final String rawPattern = cfg.get("pattern");
                final String replacement = firstNonBlank(cfg.get("replacement"), cfg.get("redactWith"), "*");

                if (!isBlank(rawPattern)) {
                    if (!(value instanceof String s)) {
                        return replacement;
                    }
                    final String pattern = resolvePatternAlias(rawPattern);
                    try {
                        final boolean hasGroups = replacement.contains("$");
                        if (hasGroups) {
                            return s.replaceAll(pattern, replacement);
                        } else {
                            return s.replaceAll(pattern, java.util.regex.Matcher.quoteReplacement(replacement));
                        }
                    } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
                        return new RedactMasking("*").mask(value);
                    }
                }

                return new RedactMasking(replacement).mask(value);
            }

            default:
                return new RedactMasking("****").mask(value);
        }
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    private static String firstNonBlank(String... vals) {
        for (String v : vals) if (!isBlank(v)) return v;
        return null;
    }


    private static String resolvePatternAlias(String raw) {
        String s = raw.trim().toLowerCase();
        if (s.startsWith("keep-last-")) {
            String nStr = s.substring("keep-last-".length()).trim();
            try {
                int n = Integer.parseInt(nStr);
                if (n >= 1) return "\\d(?=(?:\\D*\\d){" + n + "}$)";
            } catch (NumberFormatException ignored) { }
        }
        return raw;
    }
}
