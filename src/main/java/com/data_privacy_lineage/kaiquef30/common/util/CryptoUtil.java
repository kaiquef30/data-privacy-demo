package com.data_privacy_lineage.kaiquef30.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class CryptoUtil {

    private CryptoUtil() {

    }

    public static String hmac(String algo, String secret, String msg, String salt) {
        try {
            Mac mac = Mac.getInstance(algo);
            mac.init(new SecretKeySpec((secret + salt).getBytes(StandardCharsets.UTF_8), algo));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(msg.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC error", e);
        }
    }
}