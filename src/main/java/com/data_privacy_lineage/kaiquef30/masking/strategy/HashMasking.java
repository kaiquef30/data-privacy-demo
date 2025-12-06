package com.data_privacy_lineage.kaiquef30.masking.strategy;

import com.data_privacy_lineage.kaiquef30.common.util.CryptoUtil;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class HashMasking implements MaskingStrategy {

    private final String algo;
    private final String secret;
    private final String salt;

    @Override public Object mask(Object value) {
        if (value == null) return null;
        return CryptoUtil.hmac(algo, secret, value.toString(), salt);
    }
}