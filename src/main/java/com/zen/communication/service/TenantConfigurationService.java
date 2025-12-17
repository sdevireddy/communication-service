package com.zen.communication.service;

import com.zen.communication.config.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Tenant Configuration Service
 * Manages tenant-specific configurations for Google Ads, Social Media, and other integrations
 * Each tenant has their own API keys, OAuth settings, and configurations
 */
@Service
public class TenantConfigurationService {
    
    private static final Logger logger = LoggerFactory.getLogger(TenantConfigurationService.class);
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    // =====================================================
    // TENANT-SPECIFIC CONFIGURATION MANAGEMENT
    // =====================================================
    
    /**
     * Get tenant-specific Google Ads configuration
     */
    public Map<String, Object> getGoogleAdsConfig() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔧 Getting Google Ads config for tenant: {}", tenantId);
        
        try {
            // Switch to tenant schema
            switchToTenantSchema(tenantId);
            
            String sql = """
                SELECT config_key, config_value, is_encrypted 
                FROM tenant_configurations 
                WHERE module_name = 'GOOGLE_ADS' AND is_active = TRUE
                """;
            
            List<Map<String, Object>> configs = jdbcTemplate.queryForList(sql);
            Map<String, Object> googleAdsConfig = new HashMap<>();
            
            for (Map<String, Object> config : configs) {
                String key = (String) config.get("config_key");
                String value = (String) config.get("config_value");
                Boolean isEncrypted = (Boolean) config.get("is_encrypted");
                
                // Decrypt if needed
                if (Boolean.TRUE.equals(isEncrypted)) {
                    value = decryptValue(value);
                }
                
                googleAdsConfig.put(key, value);
            }
            
            // Add tenant-specific redirect URI
            String baseUrl = getBaseUrlForTenant(tenantId);
            googleAdsConfig.put("redirectUri", baseUrl + "/api/google-ads/oauth/callback");
            
            return googleAdsConfig;
            
        } catch (Exception e) {
            logger.error("❌ Failed to get Google Ads config for tenant {}: {}", tenantId, e.getMessage(), e);
            return getDefaultGoogleAdsConfig(tenantId);
        }
    }
    
    /**
     * Get tenant-specific social media configuration
     */
    public Map<String, Object> getSocialMediaConfig(String platform) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔧 Getting {} config for tenant: {}", platform, tenantId);
        
        try {
            // Switch to tenant schema
            switchToTenantSchema(tenantId);
            
            String sql = """
                SELECT config_key, config_value, is_encrypted 
                FROM tenant_configurations 
                WHERE module_name = ? AND is_active = TRUE
                """;
            
            List<Map<String, Object>> configs = jdbcTemplate.queryForList(sql, platform.toUpperCase());
            Map<String, Object> platformConfig = new HashMap<>();
            
            for (Map<String, Object> config : configs) {
                String key = (String) config.get("config_key");
                String value = (String) config.get("config_value");
                Boolean isEncrypted = (Boolean) config.get("is_encrypted");
                
                // Decrypt if needed
                if (Boolean.TRUE.equals(isEncrypted)) {
                    value = decryptValue(value);
                }
                
                platformConfig.put(key, value);
            }
            
            // Add tenant-specific redirect URI
            String baseUrl = getBaseUrlForTenant(tenantId);
            platformConfig.put("redirectUri", baseUrl + "/api/social-accounts/" + platform.toLowerCase() + "/callback");
            
            return platformConfig;
            
        } catch (Exception e) {
            logger.error("❌ Failed to get {} config for tenant {}: {}", platform, tenantId, e.getMessage(), e);
            return getDefaultSocialMediaConfig(platform, tenantId);
        }
    }
    
    /**
     * Save tenant-specific configuration
     */
    public Map<String, Object> saveTenantConfiguration(String moduleName, Map<String, Object> configurations) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("💾 Saving {} configuration for tenant: {}", moduleName, tenantId);
        
        try {
            // Switch to tenant schema
            switchToTenantSchema(tenantId);
            
            // Create configurations table if not exists
            createTenantConfigurationsTable();
            
            for (Map.Entry<String, Object> entry : configurations.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue().toString();
                boolean shouldEncrypt = isSecretKey(key);
                
                if (shouldEncrypt) {
                    value = encryptValue(value);
                }
                
                String upsertSql = """
                    INSERT INTO tenant_configurations (module_name, config_key, config_value, is_encrypted, is_active, created_at, updated_at)
                    VALUES (?, ?, ?, ?, TRUE, NOW(), NOW())
                    ON DUPLICATE KEY UPDATE 
                        config_value = VALUES(config_value),
                        is_encrypted = VALUES(is_encrypted),
                        updated_at = NOW()
                    """;
                
                jdbcTemplate.update(upsertSql, moduleName, key, value, shouldEncrypt);
            }
            
            logger.info("✅ Configuration saved successfully for tenant: {}", tenantId);
            
            return Map.of(
                "status", "success",
                "tenantId", tenantId,
                "moduleName", moduleName,
                "configCount", configurations.size(),
                "message", "Configuration saved successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to save configuration for tenant {}: {}", tenantId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to save configuration: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get tenant-specific webhook URL
     */
    public String getTenantWebhookUrl(String platform, String eventType) {
        String tenantId = TenantContext.getCurrentTenant();
        String baseUrl = getBaseUrlForTenant(tenantId);
        
        return String.format("%s/api/webhooks/%s/%s?tenant=%s", 
                           baseUrl, platform, eventType, tenantId);
    }
    
    /**
     * Get tenant-specific tracking URLs
     */
    public Map<String, String> getTenantTrackingUrls() {
        String tenantId = TenantContext.getCurrentTenant();
        String baseUrl = getBaseUrlForTenant(tenantId);
        
        return Map.of(
            "emailOpen", baseUrl + "/api/message/track/open/{communicationId}?tenant=" + tenantId,
            "linkClick", baseUrl + "/api/message/track/click/{communicationId}?tenant=" + tenantId,
            "conversion", baseUrl + "/api/analytics/conversion?tenant=" + tenantId
        );
    }
    
    // =====================================================
    // TENANT SCHEMA MANAGEMENT
    // =====================================================
    
    /**
     * Switch to tenant-specific database schema
     */
    private void switchToTenantSchema(String tenantId) {
        try {
            jdbcTemplate.execute("USE " + tenantId);
            logger.debug("🔄 Switched to tenant schema: {}", tenantId);
        } catch (Exception e) {
            logger.error("❌ Failed to switch to tenant schema {}: {}", tenantId, e.getMessage());
            throw new RuntimeException("Failed to switch to tenant schema: " + tenantId, e);
        }
    }
    
    /**
     * Create tenant configurations table if not exists
     */
    private void createTenantConfigurationsTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS tenant_configurations (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                module_name VARCHAR(50) NOT NULL,
                config_key VARCHAR(100) NOT NULL,
                config_value TEXT,
                is_encrypted BOOLEAN DEFAULT FALSE,
                is_active BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                UNIQUE KEY unique_module_key (module_name, config_key)
            ) ENGINE=InnoDB COMMENT='Tenant-specific module configurations'
            """;
        
        jdbcTemplate.execute(sql);
    }
    
    // =====================================================
    // HELPER METHODS
    // =====================================================
    
    private String getBaseUrlForTenant(String tenantId) {
        // In production, this could be tenant-specific subdomains
        // e.g., https://tenant1.yourapp.com or https://app.yourapp.com/tenant1
        return "https://" + tenantId + ".yourapp.com";
    }
    
    private boolean isSecretKey(String key) {
        String[] secretKeys = {
            "client_secret", "app_secret", "api_secret", "access_token", 
            "refresh_token", "webhook_secret", "private_key"
        };
        
        String lowerKey = key.toLowerCase();
        return Arrays.stream(secretKeys).anyMatch(lowerKey::contains);
    }
    
    private String encryptValue(String value) {
        // Implementation would use proper encryption (AES, etc.)
        // This is a placeholder
        return Base64.getEncoder().encodeToString(value.getBytes());
    }
    
    private String decryptValue(String encryptedValue) {
        // Implementation would use proper decryption
        // This is a placeholder
        try {
            return new String(Base64.getDecoder().decode(encryptedValue));
        } catch (Exception e) {
            logger.warn("Failed to decrypt value, returning as-is");
            return encryptedValue;
        }
    }
    
    private Map<String, Object> getDefaultGoogleAdsConfig(String tenantId) {
        // Return default/fallback configuration
        String baseUrl = getBaseUrlForTenant(tenantId);
        
        return Map.of(
            "clientId", "default-client-id",
            "redirectUri", baseUrl + "/api/google-ads/oauth/callback",
            "scope", "https://www.googleapis.com/auth/adwords",
            "apiVersion", "v15"
        );
    }
    
    private Map<String, Object> getDefaultSocialMediaConfig(String platform, String tenantId) {
        // Return default/fallback configuration
        String baseUrl = getBaseUrlForTenant(tenantId);
        
        Map<String, Object> config = new HashMap<>();
        config.put("redirectUri", baseUrl + "/api/social-accounts/" + platform.toLowerCase() + "/callback");
        
        switch (platform.toLowerCase()) {
            case "facebook":
                config.put("scope", "pages_manage_posts,pages_read_engagement,leads_retrieval");
                config.put("apiVersion", "v18.0");
                break;
            case "linkedin":
                config.put("scope", "r_liteprofile,r_emailaddress,w_member_social");
                config.put("apiVersion", "v2");
                break;
            case "twitter":
                config.put("scope", "tweet.read,tweet.write,users.read,offline.access");
                config.put("apiVersion", "v2");
                break;
            case "instagram":
                config.put("scope", "user_profile,user_media");
                break;
        }
        
        return config;
    }
}
