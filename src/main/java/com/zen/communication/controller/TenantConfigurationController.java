package com.zen.communication.controller;

import com.zen.communication.service.TenantConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Tenant Configuration Controller
 * Manages tenant-specific configurations for Google Ads, Social Media, and other integrations
 */
@RestController
@RequestMapping("/api/tenant/config")
@CrossOrigin(origins = "*")
public class TenantConfigurationController {

    private static final Logger logger = LoggerFactory.getLogger(TenantConfigurationController.class);

    @Autowired
    private TenantConfigurationService tenantConfigurationService;

    // =====================================================
    // GOOGLE ADS CONFIGURATION
    // =====================================================

    /**
     * Get Google Ads configuration for current tenant
     * GET /api/tenant/config/google-ads
     */
    @GetMapping("/google-ads")
    public ResponseEntity<Map<String, Object>> getGoogleAdsConfig() {
        logger.info("📋 Getting Google Ads configuration");
        
        try {
            Map<String, Object> config = tenantConfigurationService.getGoogleAdsConfig();
            
            // Remove sensitive data from response
            config.remove("clientSecret");
            config.remove("developerToken");
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "config", config
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get Google Ads config: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get configuration: " + e.getMessage()
            ));
        }
    }

    /**
     * Save Google Ads configuration for current tenant
     * POST /api/tenant/config/google-ads
     */
    @PostMapping("/google-ads")
    public ResponseEntity<Map<String, Object>> saveGoogleAdsConfig(@RequestBody Map<String, Object> config) {
        logger.info("💾 Saving Google Ads configuration");
        
        try {
            Map<String, Object> result = tenantConfigurationService.saveTenantConfiguration("GOOGLE_ADS", config);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to save Google Ads config: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to save configuration: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // SOCIAL MEDIA CONFIGURATION
    // =====================================================

    /**
     * Get social media configuration for a platform
     * GET /api/tenant/config/social-media/{platform}
     */
    @GetMapping("/social-media/{platform}")
    public ResponseEntity<Map<String, Object>> getSocialMediaConfig(@PathVariable String platform) {
        logger.info("📋 Getting {} configuration", platform);
        
        try {
            Map<String, Object> config = tenantConfigurationService.getSocialMediaConfig(platform);
            
            // Remove sensitive data from response
            config.remove("clientSecret");
            config.remove("appSecret");
            config.remove("apiSecret");
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "platform", platform,
                "config", config
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get {} config: {}", platform, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get configuration: " + e.getMessage()
            ));
        }
    }

    /**
     * Save social media configuration for a platform
     * POST /api/tenant/config/social-media/{platform}
     */
    @PostMapping("/social-media/{platform}")
    public ResponseEntity<Map<String, Object>> saveSocialMediaConfig(
            @PathVariable String platform,
            @RequestBody Map<String, Object> config) {
        logger.info("💾 Saving {} configuration", platform);
        
        try {
            Map<String, Object> result = tenantConfigurationService.saveTenantConfiguration(platform.toUpperCase(), config);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to save {} config: {}", platform, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to save configuration: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // WEBHOOK CONFIGURATION
    // =====================================================

    /**
     * Get webhook URLs for current tenant
     * GET /api/tenant/config/webhooks
     */
    @GetMapping("/webhooks")
    public ResponseEntity<Map<String, Object>> getWebhookUrls() {
        logger.info("📋 Getting webhook URLs");
        
        try {
            Map<String, Object> webhookUrls = Map.of(
                "googleAds", tenantConfigurationService.getTenantWebhookUrl("google-ads", "lead"),
                "facebook", tenantConfigurationService.getTenantWebhookUrl("facebook", "all"),
                "linkedin", tenantConfigurationService.getTenantWebhookUrl("linkedin", "all"),
                "twitter", tenantConfigurationService.getTenantWebhookUrl("twitter", "all"),
                "instagram", tenantConfigurationService.getTenantWebhookUrl("instagram", "all"),
                "whatsapp", tenantConfigurationService.getTenantWebhookUrl("whatsapp", "message")
            );
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "webhookUrls", webhookUrls
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get webhook URLs: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get webhook URLs: " + e.getMessage()
            ));
        }
    }

    /**
     * Get tracking URLs for current tenant
     * GET /api/tenant/config/tracking
     */
    @GetMapping("/tracking")
    public ResponseEntity<Map<String, Object>> getTrackingUrls() {
        logger.info("📋 Getting tracking URLs");
        
        try {
            Map<String, String> trackingUrls = tenantConfigurationService.getTenantTrackingUrls();
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "trackingUrls", trackingUrls
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get tracking URLs: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get tracking URLs: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // CONFIGURATION VALIDATION
    // =====================================================

    /**
     * Validate tenant configuration for a module
     * POST /api/tenant/config/validate/{module}
     */
    @PostMapping("/validate/{module}")
    public ResponseEntity<Map<String, Object>> validateConfiguration(@PathVariable String module) {
        logger.info("✅ Validating {} configuration", module);
        
        try {
            Map<String, Object> validation = validateModuleConfiguration(module);
            
            return ResponseEntity.ok(validation);
            
        } catch (Exception e) {
            logger.error("Failed to validate {} configuration: {}", module, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to validate configuration: " + e.getMessage()
            ));
        }
    }

    /**
     * Get configuration status for all modules
     * GET /api/tenant/config/status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getConfigurationStatus() {
        logger.info("📊 Getting configuration status");
        
        try {
            Map<String, Object> status = Map.of(
                "googleAds", validateModuleConfiguration("google-ads"),
                "facebook", validateModuleConfiguration("facebook"),
                "linkedin", validateModuleConfiguration("linkedin"),
                "twitter", validateModuleConfiguration("twitter"),
                "instagram", validateModuleConfiguration("instagram"),
                "whatsapp", validateModuleConfiguration("whatsapp")
            );
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "configurationStatus", status
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get configuration status: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get configuration status: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // HELPER METHODS
    // =====================================================

    private Map<String, Object> validateModuleConfiguration(String module) {
        try {
            Map<String, Object> config;
            
            switch (module.toLowerCase()) {
                case "google-ads":
                    config = tenantConfigurationService.getGoogleAdsConfig();
                    return validateGoogleAdsConfig(config);
                case "facebook":
                case "linkedin":
                case "twitter":
                case "instagram":
                    config = tenantConfigurationService.getSocialMediaConfig(module);
                    return validateSocialMediaConfig(module, config);
                default:
                    return Map.of(
                        "valid", false,
                        "message", "Unknown module: " + module
                    );
            }
            
        } catch (Exception e) {
            return Map.of(
                "valid", false,
                "message", "Configuration validation failed: " + e.getMessage()
            );
        }
    }

    private Map<String, Object> validateGoogleAdsConfig(Map<String, Object> config) {
        boolean hasClientId = config.containsKey("clientId") && config.get("clientId") != null;
        boolean hasClientSecret = config.containsKey("clientSecret") && config.get("clientSecret") != null;
        boolean hasDeveloperToken = config.containsKey("developerToken") && config.get("developerToken") != null;
        
        boolean isValid = hasClientId && hasClientSecret && hasDeveloperToken;
        
        return Map.of(
            "valid", isValid,
            "message", isValid ? "Configuration is valid" : "Missing required fields",
            "requiredFields", Map.of(
                "clientId", hasClientId,
                "clientSecret", hasClientSecret,
                "developerToken", hasDeveloperToken
            )
        );
    }

    private Map<String, Object> validateSocialMediaConfig(String platform, Map<String, Object> config) {
        boolean hasClientId = config.containsKey("clientId") && config.get("clientId") != null;
        boolean hasAppId = config.containsKey("appId") && config.get("appId") != null;
        boolean hasSecret = (config.containsKey("clientSecret") && config.get("clientSecret") != null) ||
                           (config.containsKey("appSecret") && config.get("appSecret") != null);
        
        boolean isValid = (hasClientId || hasAppId) && hasSecret;
        
        return Map.of(
            "valid", isValid,
            "message", isValid ? "Configuration is valid" : "Missing required fields",
            "requiredFields", Map.of(
                "clientId", hasClientId || hasAppId,
                "secret", hasSecret
            )
        );
    }
}
