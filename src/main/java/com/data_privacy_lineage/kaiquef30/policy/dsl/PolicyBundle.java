package com.data_privacy_lineage.kaiquef30.policy.dsl;

import lombok.Data;
import java.util.List;

@Data
public class PolicyBundle {

    private String version;
    private List<MaskingRule> masking;
    private List<ConsentRule> consent;

}
