package com.venu.Metricscollector.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class ServiceTokenFilter implements HandlerInterceptor {

    private static final String HEADER_NAME = "X-Service-Token";

    private final byte[] expectedToken;

    public ServiceTokenFilter(@Value("${metrics.service-token:}") String serviceToken) {
        if (serviceToken == null || serviceToken.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("METRICS_SERVICE_TOKEN must contain at least 32 bytes");
        }
        this.expectedToken = serviceToken.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String suppliedToken = request.getHeader(HEADER_NAME);
        if (suppliedToken == null || !MessageDigest.isEqual(
                expectedToken, suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        return true;
    }
}