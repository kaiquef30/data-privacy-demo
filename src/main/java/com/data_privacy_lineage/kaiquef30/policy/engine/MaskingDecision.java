package com.data_privacy_lineage.kaiquef30.policy.engine;


import com.data_privacy_lineage.kaiquef30.policy.model.MaskingAction;

import java.util.Map;

public record MaskingDecision(MaskingAction action, Map<String,String> config) {

    public static MaskingDecision of(MaskingAction a, Map<String,String> c) {
        return new MaskingDecision(a,c);
    }
}