package com.data_privacy_lineage.kaiquef30.common.security;


import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component("privacyRequestContextFilter")
public class RequestContextFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String user = safe(req.getHeader("X-User-Id"), "anonymous");
        String purpose = safe(req.getHeader("X-Purpose"), "");
        String legal = safe(req.getHeader("X-Legal-Basis"), "");
        boolean consent = Boolean.parseBoolean(safe(req.getHeader("X-Consent-Granted"), "false"));
        request.setAttribute(RequestContext.ATTR, new RequestContext(user, purpose, legal, consent));
        chain.doFilter(request, response);
    }

    private String safe(String v, String d) {
        return v == null ? d : v;
    }
}