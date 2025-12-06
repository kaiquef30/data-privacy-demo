package com.data_privacy_lineage.kaiquef30.masking.strategy;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RedactMasking implements MaskingStrategy {
    private final String token;
    @Override public Object mask(Object value) {
        return value == null ? null : token;
    }
}