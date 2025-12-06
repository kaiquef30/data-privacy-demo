package com.data_privacy_lineage.kaiquef30.common.util;

import java.util.*;

public final class SamplingUtil {

    private SamplingUtil(){

    }

    public static Set<String> classify(String value) {
        Set<String> tags = new HashSet<>();
        if (value == null) return tags;
        RegexLibrary.KNOWN.forEach((name, pattern) -> {
            if (pattern.matcher(value).find()) tags.add(name);
        });
        if (tags.contains("EMAIL") || tags.contains("CPF") || tags.contains("PHONE")) tags.add("PII");
        return tags;
    }
}
