package com.zen.communication.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web configuration for Communication Service
 * Registers interceptors for tenant schema validation
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private TenantSchemaInterceptor tenantSchemaInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tenantSchemaInterceptor)
                .addPathPatterns("/api/**")  // Apply to all API endpoints
                .excludePathPatterns(
                    "/actuator/**",
                    "/health/**",
                    "/info/**",
                    "/metrics/**",
                    "/swagger-ui/**",
                    "/api-docs/**"
                );
    }
}
