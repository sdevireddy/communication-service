package com.zen.communication.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Interceptor that validates tenant schema before processing communication requests
 * Ensures all required communication tables exist in the tenant schema
 */
@Component
public class TenantSchemaInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TenantSchemaInterceptor.class);

    @Autowired
    private TenantSchemaValidator schemaValidator;

    @Autowired
    private CurrentTenantIdentifierResolverImpl tenantResolver;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        
        // Skip validation for health checks and non-API endpoints
        String requestPath = request.getRequestURI();
        if (isSystemEndpoint(requestPath)) {
            return true;
        }

        try {
            // Get current tenant from request context
            String tenantId = tenantResolver.resolveCurrentTenantIdentifier();
            
            if (tenantId != null && !tenantId.trim().isEmpty()) {
                log.debug("🔍 Validating schema for tenant: {} (path: {})", tenantId, requestPath);
                
                // Validate and auto-provision schema if needed
                schemaValidator.ensureTenantSchemaReady(tenantId);
                
                log.debug("✅ Schema validation completed for tenant: {}", tenantId);
            } else {
                log.debug("⚠️ No tenant context found for request: {}", requestPath);
            }

        } catch (Exception e) {
            log.error("❌ Schema validation failed for request {}: {}", requestPath, e.getMessage(), e);
            
            // Don't block the request - log error and continue
            // The actual database operation will fail with a more specific error
            log.warn("⚠️ Continuing request despite schema validation failure");
        }

        return true;
    }

    /**
     * Check if this is a system endpoint that doesn't require tenant schema validation
     */
    private boolean isSystemEndpoint(String path) {
        return path.startsWith("/actuator/") ||
               path.startsWith("/health") ||
               path.startsWith("/info") ||
               path.startsWith("/metrics") ||
               path.equals("/") ||
               path.startsWith("/swagger") ||
               path.startsWith("/api-docs") ||
               path.startsWith("/webjars/") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.endsWith(".ico");
    }
}
