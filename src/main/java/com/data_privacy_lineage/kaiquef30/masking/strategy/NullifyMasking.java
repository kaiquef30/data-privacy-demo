package com.data_privacy_lineage.kaiquef30.masking.strategy;

public class NullifyMasking implements MaskingStrategy {

    @Override
    public Object mask(Object value) {
        return null;
    }
}