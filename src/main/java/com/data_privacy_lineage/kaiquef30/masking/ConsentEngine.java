package com.data_privacy_lineage.kaiquef30.masking;

import java.util.List;
import java.util.Map;

public interface ConsentEngine {

    ConsentDecision evaluate(ColumnRef column, List<String> tags, Map<String,String> attributes);

}