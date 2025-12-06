package com.data_privacy_lineage.kaiquef30.masking;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ApplyMasking {

    String datasetParam() default "datasetUrn";
}