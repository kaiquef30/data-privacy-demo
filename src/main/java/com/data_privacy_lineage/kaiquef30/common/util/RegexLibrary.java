package com.data_privacy_lineage.kaiquef30.common.util;

import java.util.Map;
import java.util.regex.Pattern;

public final class RegexLibrary {

    private RegexLibrary() {

    }
    public static final Map<String, Pattern> KNOWN = Map.of(
            "EMAIL", Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"),
            "CPF", Pattern.compile("\\b\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}\\b"),
            "PHONE", Pattern.compile("\\+?\\d{2}\\s?\\d{4,5}-?\\d{4}")
    );
}