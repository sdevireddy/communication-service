package com.zen.communication.controller;

import com.zen.communication.config.TenantSchemaValidator;
import com.zen.communication.config.CurrentTenantIdentifierResolverImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Management endpoints for communication service schema operations
 * Provides tools for validating and managing tenant schemas
 */
@RestController
@RequestMapping("/api/admin/schema")
public class SchemaManagementController {

    private static final Logger log = LoggerFactory.getLogger(SchemaManagementController.class);

    @Autowired
    private TenantSchemaValidator schemaValidator;

    @Autowired
    private CurrentTenantIdentifierResolverImpl tenantResolver;

    /**
     * Check schema status for current tenant
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSchemaStatus() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String tenantId = tenantResolver.resolveCurrentTenantIdentifier();
            
            if (tenantId == null || tenantId.trim().isEmpty()) {
                response.put("error", "No tenant context found");
                return ResponseEntity.badRequest().body(response);
            }

            response.put("tenantId", tenantId);
            response.put("validated", schemaValidator.isValidated(tenantId));
            response.put("status", "Schema status retrieved successfully");
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to get schema status: {}", e.getMessage(), e);
            response.put("error", "Failed to get schema status: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Validate schema for current tenant
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateSchema() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String tenantId = tenantResolver.resolveCurrentTenantIdentifier();
            
            if (tenantId == null || tenantId.trim().isEmpty()) {
                response.put("error", "No tenant context found");
                return ResponseEntity.badRequest().body(response);
            }

            // Clear cache and re-validate
            schemaValidator.clearValidationCache(tenantId);
            schemaValidator.ensureTenantSchemaReady(tenantId);

            response.put("tenantId", tenantId);
            response.put("status", "Schema validated and provisioned successfully");
            response.put("validated", true);
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to validate schema: {}", e.getMessage(), e);
            response.put("error", "Failed to validate schema: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Validate schema for specific tenant (admin only)
     */
    @PostMapping("/validate/{tenantId}")
    public ResponseEntity<Map<String, Object>> validateSchemaForTenant(@PathVariable String tenantId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (tenantId == null || tenantId.trim().isEmpty()) {
                response.put("error", "Invalid tenant ID");
                return ResponseEntity.badRequest().body(response);
            }

            // Clear cache and re-validate
            schemaValidator.clearValidationCache(tenantId);
            schemaValidator.ensureTenantSchemaReady(tenantId);

            response.put("tenantId", tenantId);
            response.put("status", "Schema validated and provisioned successfully");
            response.put("validated", true);
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to validate schema for tenant {}: {}", tenantId, e.getMessage(), e);
            response.put("error", "Failed to validate schema: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Clear validation cache for current tenant
     */
    @PostMapping("/cache/clear")
    public ResponseEntity<Map<String, Object>> clearCache() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String tenantId = tenantResolver.resolveCurrentTenantIdentifier();
            
            if (tenantId == null || tenantId.trim().isEmpty()) {
                response.put("error", "No tenant context found");
                return ResponseEntity.badRequest().body(response);
            }

            schemaValidator.clearValidationCache(tenantId);

            response.put("tenantId", tenantId);
            response.put("status", "Validation cache cleared successfully");
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to clear cache: {}", e.getMessage(), e);
            response.put("error", "Failed to clear cache: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Clear all validation cache (admin only)
     */
    @PostMapping("/cache/clear-all")
    public ResponseEntity<Map<String, Object>> clearAllCache() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            schemaValidator.clearAllValidationCache();
            response.put("status", "All validation cache cleared successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to clear all cache: {}", e.getMessage(), e);
            response.put("error", "Failed to clear all cache: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
