package com.data_privacy_lineage.kaiquef30.masking.strategy;

import com.data_privacy_lineage.kaiquef30.common.util.CryptoUtil;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TokenizeMasking implements MaskingStrategy {

    private final String secret;
    private final String salt;
    @Override public Object mask(Object value) {
        if (value == null) return null;
        String h = CryptoUtil.hmac("HmacSHA256", secret, value.toString(), salt);
        return "tok_" + h.substring(0, 24);
    }
}