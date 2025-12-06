package com.data_privacy_lineage.kaiquef30.common.security;

public record RequestContext(String userId, String purpose, String legalBasis, boolean consentGranted) {
    public static final String ATTR = "DPL_REQUEST_CONTEXT";
}
