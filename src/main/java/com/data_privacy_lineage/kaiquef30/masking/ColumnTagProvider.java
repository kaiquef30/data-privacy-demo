package com.data_privacy_lineage.kaiquef30.masking;

import java.util.List;

public interface ColumnTagProvider {

    List<String> tagsFor(String datasetUrn, String columnName);

}