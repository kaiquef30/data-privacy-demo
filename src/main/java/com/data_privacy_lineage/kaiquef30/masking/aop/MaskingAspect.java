
package com.data_privacy_lineage.kaiquef30.masking.aop;

import com.data_privacy_lineage.kaiquef30.catalog.service.CatalogService;
import com.data_privacy_lineage.kaiquef30.catalog.service.MaskingService;
import com.data_privacy_lineage.kaiquef30.common.annotations.Masked;
import com.data_privacy_lineage.kaiquef30.common.annotations.SensitiveField;
import com.data_privacy_lineage.kaiquef30.common.security.RequestContext;
import com.data_privacy_lineage.kaiquef30.policy.engine.PolicyEngine;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Aspect
@Component
@RequiredArgsConstructor
public class MaskingAspect {

    private final PolicyEngine engine;
    private final MaskingService masking;
    private final CatalogService catalog;
    private final HttpServletRequest request;

    @Around("@annotation(masked)")
    public Object doMasking(ProceedingJoinPoint pjp, Masked masked) throws Throwable {
        Object obj = pjp.proceed();

        String urn = resolveUrn(masked, pjp.getArgs());

        RequestContext ctx = (RequestContext) request.getAttribute(RequestContext.ATTR);
        if (ctx == null) ctx = new RequestContext("anonymous","","", false);

        Set<String> colsTouched = new HashSet<>();
        maskObjectRecursive(obj, urn, ctx, colsTouched);

        if (!colsTouched.isEmpty()) {
            catalog.audit(
                    ctx.userId(), ctx.purpose(), ctx.legalBasis(), urn,
                    colsTouched.toArray(String[]::new),
                    "VIEW", "MASK"
            );
        }
        return obj;
    }

    private String resolveUrn(Masked masked, Object[] args) {
        String headerUrn = request.getHeader("X-Resource-Urn");
        if (headerUrn != null && !headerUrn.isBlank()) return headerUrn;

        for (Object a : args) {
            if (a == null) continue;
            try {
                Field f = a.getClass().getDeclaredField("datasetUrn");
                f.setAccessible(true);
                Object v = f.get(a);
                if (v != null) {
                    String s = String.valueOf(v);
                    if (!s.isBlank()) return s;
                }
            } catch (NoSuchFieldException | IllegalAccessException ignored) {}
        }
        if (masked != null && masked.resourceUrn() != null && !masked.resourceUrn().isBlank()) {
            return masked.resourceUrn();
        }
        return "unknown";
    }

    private void maskObjectRecursive(Object obj, String urn, RequestContext ctx, Set<String> colsTouched) {
        if (obj == null) return;
        if (obj instanceof List<?> list) {
            for (Object e : list) maskObjectRecursive(e, urn, ctx, colsTouched);
            return;
        }
        Class<?> clz = obj.getClass();
        if (clz.isArray()) {
            int len = Array.getLength(obj);
            for (int i=0;i<len;i++) {
                maskObjectRecursive(Array.get(obj,i), urn, ctx, colsTouched);
            }
            return;
        }
        for (Field f : clz.getDeclaredFields()) {
            SensitiveField ann = f.getAnnotation(SensitiveField.class);
            if (ann == null) continue;
            String col = ann.column();
            f.setAccessible(true);
            try {
                Object val = f.get(obj);
                if (val == null) continue;
                var decision = engine.decide(urn, col, ctx);
                Object maskedVal = masking.apply(decision, val);
                if (!val.equals(maskedVal)) {
                    f.set(obj, maskedVal);
                    colsTouched.add(col);
                }
            } catch (IllegalAccessException ignored) {}
        }
    }
}
