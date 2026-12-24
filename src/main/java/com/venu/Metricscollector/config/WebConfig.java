package com.venu.Metricscollector.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ServiceTokenFilter serviceTokenFilter;

    public WebConfig(ServiceTokenFilter serviceTokenFilter) {
        this.serviceTokenFilter = serviceTokenFilter;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(serviceTokenFilter)
                .addPathPatterns("/api/metrics", "/api/metrics/**");
    }
}