package com.data_privacy_lineage.kaiquef30.common.annotations;



import java.lang.annotation.*;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Masked {
    String resourceUrn();
}