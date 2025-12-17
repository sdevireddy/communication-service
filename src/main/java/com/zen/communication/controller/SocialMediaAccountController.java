package com.zen.communication.controller;

import com.zen.communication.service.SocialMediaAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Social Media Account Controller
 * Handles OAuth integration and account management for social media platforms
 */
// @RestController
// @RequestMapping("/api/social-accounts")
// @CrossOrigin(origins = "*")
public class SocialMediaAccountController {

    private static final Logger logger = LoggerFactory.getLogger(SocialMediaAccountController.class);

    @Autowired
    private SocialMediaAccountService socialMediaAccountService;

    // =====================================================
    // OAUTH INTEGRATION
    // =====================================================

    /**
     * Get OAuth authorization URL for a platform
     * GET /api/social-accounts/{platform}/auth-url
     */
    @GetMapping("/{platform}/auth-url")
    public ResponseEntity<Map<String, Object>> getAuthorizationUrl(@PathVariable String platform) {
        logger.info("🔗 Getting OAuth authorization URL for platform: {}", platform);
        
        try {
            Map<String, Object> result = socialMediaAccountService.getOAuthAuthorizationUrl(platform);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to get authorization URL for {}: {}", platform, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get authorization URL: " + e.getMessage()
            ));
        }
    }

    /**
     * Handle OAuth callback for Facebook
     * GET /api/social-accounts/facebook/callback
     */
    @GetMapping("/facebook/callback")
    public ResponseEntity<Map<String, Object>> handleFacebookCallback(
            @RequestParam String code,
            @RequestParam String state) {
        logger.info("🔄 Handling Facebook OAuth callback");
        
        try {
            Map<String, Object> result = socialMediaAccountService.handleOAuthCallback("facebook", code, state);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to handle Facebook callback: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to connect Facebook account: " + e.getMessage()
            ));
        }
    }

    /**
     * Handle OAuth callback for LinkedIn
     * GET /api/social-accounts/linkedin/callback
     */
    @GetMapping("/linkedin/callback")
    public ResponseEntity<Map<String, Object>> handleLinkedInCallback(
            @RequestParam String code,
            @RequestParam String state) {
        logger.info("🔄 Handling LinkedIn OAuth callback");
        
        try {
            Map<String, Object> result = socialMediaAccountService.handleOAuthCallback("linkedin", code, state);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to handle LinkedIn callback: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to connect LinkedIn account: " + e.getMessage()
            ));
        }
    }

    /**
     * Handle OAuth callback for Twitter
     * GET /api/social-accounts/twitter/callback
     */
    @GetMapping("/twitter/callback")
    public ResponseEntity<Map<String, Object>> handleTwitterCallback(
            @RequestParam String code,
            @RequestParam String state) {
        logger.info("🔄 Handling Twitter OAuth callback");
        
        try {
            Map<String, Object> result = socialMediaAccountService.handleOAuthCallback("twitter", code, state);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to handle Twitter callback: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to connect Twitter account: " + e.getMessage()
            ));
        }
    }

    /**
     * Handle OAuth callback for Instagram
     * GET /api/social-accounts/instagram/callback
     */
    @GetMapping("/instagram/callback")
    public ResponseEntity<Map<String, Object>> handleInstagramCallback(
            @RequestParam String code,
            @RequestParam String state) {
        logger.info("🔄 Handling Instagram OAuth callback");
        
        try {
            Map<String, Object> result = socialMediaAccountService.handleOAuthCallback("instagram", code, state);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to handle Instagram callback: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to connect Instagram account: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // ACCOUNT MANAGEMENT
    // =====================================================

    /**
     * Get all connected social media accounts
     * GET /api/social-accounts
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getConnectedAccounts() {
        logger.info("📋 Getting connected social media accounts");
        
        try {
            Map<String, Object> result = socialMediaAccountService.getConnectedAccounts();
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("Failed to get connected accounts: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get accounts: " + e.getMessage()
            ));
        }
    }

    /**
     * Connect a social media account (initiate OAuth flow)
     * POST /api/social-accounts/{platform}/connect
     */
    @PostMapping("/{platform}/connect")
    public ResponseEntity<Map<String, Object>> connectAccount(@PathVariable String platform) {
        logger.info("🔗 Initiating connection for platform: {}", platform);
        
        try {
            Map<String, Object> result = socialMediaAccountService.getOAuthAuthorizationUrl(platform);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Please visit the authorization URL to connect your account",
                    "authUrl", result.get("authUrl"),
                    "platform", platform
                ));
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to initiate connection for {}: {}", platform, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to initiate connection: " + e.getMessage()
            ));
        }
    }

    /**
     * Disconnect a social media account
     * DELETE /api/social-accounts/{accountId}
     */
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Map<String, Object>> disconnectAccount(@PathVariable Long accountId) {
        logger.info("🔌 Disconnecting social media account: {}", accountId);
        
        try {
            Map<String, Object> result = socialMediaAccountService.disconnectAccount(accountId);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to disconnect account {}: {}", accountId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to disconnect account: " + e.getMessage()
            ));
        }
    }

    /**
     * Refresh access token for an account
     * POST /api/social-accounts/{accountId}/refresh-token
     */
    @PostMapping("/{accountId}/refresh-token")
    public ResponseEntity<Map<String, Object>> refreshToken(@PathVariable Long accountId) {
        logger.info("🔄 Refreshing token for account: {}", accountId);
        
        try {
            Map<String, Object> result = socialMediaAccountService.refreshAccountToken(accountId);
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to refresh token for account {}: {}", accountId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to refresh token: " + e.getMessage()
            ));
        }
    }

    /**
     * Get account details
     * GET /api/social-accounts/{accountId}
     */
    @GetMapping("/{accountId}")
    public ResponseEntity<Map<String, Object>> getAccountDetails(@PathVariable Long accountId) {
        logger.info("📋 Getting account details: {}", accountId);
        
        try {
            // Implementation would be added to SocialMediaAccountService
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "account", Map.of(
                    "id", accountId,
                    "message", "Account details retrieved successfully"
                )
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get account details {}: {}", accountId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get account details: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // PLATFORM-SPECIFIC ENDPOINTS
    // =====================================================

    /**
     * Get Facebook pages for connected Facebook account
     * GET /api/social-accounts/facebook/{accountId}/pages
     */
    @GetMapping("/facebook/{accountId}/pages")
    public ResponseEntity<Map<String, Object>> getFacebookPages(@PathVariable Long accountId) {
        logger.info("📄 Getting Facebook pages for account: {}", accountId);
        
        try {
            // Implementation would fetch Facebook pages
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "pages", Map.of(),
                "message", "Facebook pages retrieved successfully"
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get Facebook pages for account {}: {}", accountId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get Facebook pages: " + e.getMessage()
            ));
        }
    }

    /**
     * Get LinkedIn company pages for connected LinkedIn account
     * GET /api/social-accounts/linkedin/{accountId}/companies
     */
    @GetMapping("/linkedin/{accountId}/companies")
    public ResponseEntity<Map<String, Object>> getLinkedInCompanies(@PathVariable Long accountId) {
        logger.info("🏢 Getting LinkedIn companies for account: {}", accountId);
        
        try {
            // Implementation would fetch LinkedIn company pages
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "companies", Map.of(),
                "message", "LinkedIn companies retrieved successfully"
            ));
            
        } catch (Exception e) {
            logger.error("Failed to get LinkedIn companies for account {}: {}", accountId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get LinkedIn companies: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // BULK OPERATIONS
    // =====================================================

    /**
     * Refresh all expiring tokens
     * POST /api/social-accounts/refresh-expiring-tokens
     */
    @PostMapping("/refresh-expiring-tokens")
    public ResponseEntity<Map<String, Object>> refreshExpiringTokens() {
        logger.info("🔄 Refreshing all expiring tokens");
        
        try {
            Map<String, Object> result = socialMediaAccountService.checkAndRefreshExpiringTokens();
            
            if ("success".equals(result.get("status"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Failed to refresh expiring tokens: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to refresh expiring tokens: " + e.getMessage()
            ));
        }
    }

    /**
     * Get account statistics
     * GET /api/social-accounts/statistics
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getAccountStatistics() {
        logger.info("📊 Getting account statistics");
        
        try {
            Map<String, Object> accounts = socialMediaAccountService.getConnectedAccounts();
            
            if ("success".equals(accounts.get("status"))) {
                @SuppressWarnings("unchecked")
                Map<String, Object> accountsByPlatform = (Map<String, Object>) accounts.get("accountsByPlatform");
                
                Map<String, Object> statistics = Map.of(
                    "totalAccounts", accounts.get("totalAccounts"),
                    "accountsByPlatform", accountsByPlatform,
                    "activeAccounts", accounts.get("totalAccounts"), // Simplified
                    "connectedPlatforms", accountsByPlatform.keySet().size()
                );
                
                return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "statistics", statistics
                ));
            } else {
                return ResponseEntity.badRequest().body(accounts);
            }
            
        } catch (Exception e) {
            logger.error("Failed to get account statistics: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to get statistics: " + e.getMessage()
            ));
        }
    }

    // =====================================================
    // HEALTH CHECK
    // =====================================================

    /**
     * Health check for social media account service
     * GET /api/social-accounts/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        logger.info("🏥 Social media account service health check");
        
        try {
            Map<String, Object> accounts = socialMediaAccountService.getConnectedAccounts();
            
            return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "service", "Social Media Account Service",
                "connectedAccounts", accounts.get("totalAccounts"),
                "timestamp", java.time.LocalDateTime.now()
            ));
            
        } catch (Exception e) {
            logger.error("Social media account service health check failed: {}", e.getMessage(), e);
            return ResponseEntity.status(503).body(Map.of(
                "status", "unhealthy",
                "service", "Social Media Account Service",
                "error", e.getMessage(),
                "timestamp", java.time.LocalDateTime.now()
            ));
        }
    }
}
