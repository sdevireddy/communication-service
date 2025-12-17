package com.zen.communication.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zen.communication.config.TenantContext;
import com.zen.communication.repository.SocialMediaAccountRepository;
import com.zen.entities.tenant.SocialMediaAccount;

/**
 * Social Media Account Service
 * Manages OAuth integration and account registration for social media platforms
 */
@Service
@Transactional
public class SocialMediaAccountService {
    
    private static final Logger logger = LoggerFactory.getLogger(SocialMediaAccountService.class);
    
    @Autowired
    private SocialMediaAccountRepository socialMediaAccountRepository;
    
    @Autowired
    private TenantConfigurationService tenantConfigurationService;
    
    // =====================================================
    // OAUTH INTEGRATION
    // =====================================================
    
    /**
     * Get OAuth authorization URL for a platform (tenant-specific)
     */
    public Map<String, Object> getOAuthAuthorizationUrl(String platform) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔗 Getting OAuth URL for platform: {} (tenant: {})", platform, tenantId);
        
        try {
            // Get tenant-specific configuration for this platform
            Map<String, Object> tenantConfig = tenantConfigurationService.getSocialMediaConfig(platform);
            
            // Validate tenant has configuration for this platform
            if (!tenantConfig.containsKey("clientId") && !tenantConfig.containsKey("appId")) {
                return Map.of(
                    "status", "error",
                    "message", platform + " not configured for this tenant. Please contact administrator."
                );
            }
            
            String authUrl;
            String state = generateState(tenantId, platform);
            
            switch (platform.toLowerCase()) {
                case "facebook":
                    authUrl = buildFacebookAuthUrl(state, tenantConfig);
                    break;
                case "linkedin":
                    authUrl = buildLinkedInAuthUrl(state, tenantConfig);
                    break;
                case "twitter":
                    authUrl = buildTwitterAuthUrl(state, tenantConfig);
                    break;
                case "instagram":
                    authUrl = buildInstagramAuthUrl(state, tenantConfig);
                    break;
                default:
                    return Map.of(
                        "status", "error",
                        "message", "Unsupported platform: " + platform
                    );
            }
            
            return Map.of(
                "status", "success",
                "tenantId", tenantId,
                "platform", platform,
                "authUrl", authUrl,
                "state", state,
                "redirectUri", tenantConfig.get("redirectUri"),
                "webhookUrl", tenantConfigurationService.getTenantWebhookUrl(platform, "all"),
                "message", "OAuth authorization URL generated successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get OAuth URL for {} (tenant: {}): {}", platform, tenantId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to generate OAuth URL: " + e.getMessage()
            );
        }
    }
    
    /**
     * Handle OAuth callback and connect account
     */
    public Map<String, Object> handleOAuthCallback(String platform, String code, String state) {
        logger.info("🔄 Handling OAuth callback for platform: {}", platform);
        
        try {
            // Validate state parameter
            Map<String, String> stateData = parseState(state);
            String tenantId = stateData.get("tenantId");
            
            if (tenantId == null) {
                return Map.of(
                    "status", "error",
                    "message", "Invalid state parameter"
                );
            }
            
            // Exchange code for access token
            Map<String, Object> tokenData = exchangeCodeForToken(platform, code);
            
            if (!"success".equals(tokenData.get("status"))) {
                return tokenData;
            }
            
            // Get account information
            Map<String, Object> accountInfo = getAccountInfo(platform, (String) tokenData.get("accessToken"));
            
            if (!"success".equals(accountInfo.get("status"))) {
                return accountInfo;
            }
            
            // Create or update account record
            SocialMediaAccount account = createOrUpdateAccount(tenantId, platform, tokenData, accountInfo);
            
            logger.info("✅ Social media account connected successfully: {} ({})", platform, account.getAccountId());
            
            return Map.of(
                "status", "success",
                "platform", platform,
                "accountId", account.getId(),
                "accountName", account.getAccountName(),
                "accountUsername", account.getAccountUsername(),
                "message", "Account connected successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to handle OAuth callback for {}: {}", platform, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to connect account: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // ACCOUNT MANAGEMENT
    // =====================================================
    
    /**
     * Get all connected social media accounts for current tenant
     */
    public Map<String, Object> getConnectedAccounts() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📋 Getting connected social media accounts for tenant: {}", tenantId);
        
        try {
            List<SocialMediaAccount> accounts = socialMediaAccountRepository.findByTenantId(tenantId);
            
            List<Map<String, Object>> accountList = new ArrayList<>();
            for (SocialMediaAccount account : accounts) {
                Map<String, Object> accountInfo = new HashMap<>();
                accountInfo.put("id", account.getId());
                accountInfo.put("platform", account.getPlatform());
                accountInfo.put("accountId", account.getAccountId());
                accountInfo.put("accountName", account.getAccountName());
                accountInfo.put("accountUsername", account.getAccountUsername());
                accountInfo.put("isActive", account.getIsActive());
                accountInfo.put("isVerified", account.getIsVerified());
                accountInfo.put("businessAccount", account.getBusinessAccount());
                accountInfo.put("followerCount", account.getFollowerCount());
                accountInfo.put("profilePictureUrl", account.getProfilePictureUrl());
                accountInfo.put("syncStatus", account.getSyncStatus());
                accountInfo.put("lastSyncAt", account.getLastSyncAt());
                accountInfo.put("tokenExpired", account.isTokenExpired());
                accountInfo.put("createdAt", account.getCreatedAt());
                
                accountList.add(accountInfo);
            }
            
            // Group by platform
            Map<String, List<Map<String, Object>>> accountsByPlatform = new HashMap<>();
            for (Map<String, Object> account : accountList) {
                String platform = (String) account.get("platform");
                accountsByPlatform.computeIfAbsent(platform, k -> new ArrayList<>()).add(account);
            }
            
            return Map.of(
                "status", "success",
                "accounts", accountList,
                "accountsByPlatform", accountsByPlatform,
                "totalAccounts", accounts.size()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get connected accounts: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get accounts: " + e.getMessage()
            );
        }
    }
    
    /**
     * Disconnect a social media account
     */
    public Map<String, Object> disconnectAccount(Long accountId) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔌 Disconnecting social media account: {} (tenant: {})", accountId, tenantId);
        
        try {
            Optional<SocialMediaAccount> accountOpt = socialMediaAccountRepository.findById(accountId);
            
            if (accountOpt.isEmpty()) {
                return Map.of(
                    "status", "error",
                    "message", "Account not found"
                );
            }
            
            SocialMediaAccount account = accountOpt.get();
            
            // Verify tenant ownership
            if (!tenantId.equals(account.getTenantId())) {
                return Map.of(
                    "status", "error",
                    "message", "Account not found"
                );
            }
            
            // Revoke tokens if possible
            revokeAccountTokens(account);
            
            // Deactivate account
            account.setIsActive(false);
            account.setSyncStatus("DISCONNECTED");
            account.setAccessToken(null);
            account.setRefreshToken(null);
            socialMediaAccountRepository.save(account);
            
            logger.info("✅ Social media account disconnected: {} ({})", account.getPlatform(), account.getAccountId());
            
            return Map.of(
                "status", "success",
                "message", "Account disconnected successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to disconnect account {}: {}", accountId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to disconnect account: " + e.getMessage()
            );
        }
    }
    
    /**
     * Refresh access token for an account
     */
    public Map<String, Object> refreshAccountToken(Long accountId) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔄 Refreshing token for account: {} (tenant: {})", accountId, tenantId);
        
        try {
            Optional<SocialMediaAccount> accountOpt = socialMediaAccountRepository.findById(accountId);
            
            if (accountOpt.isEmpty()) {
                return Map.of(
                    "status", "error",
                    "message", "Account not found"
                );
            }
            
            SocialMediaAccount account = accountOpt.get();
            
            // Verify tenant ownership
            if (!tenantId.equals(account.getTenantId())) {
                return Map.of(
                    "status", "error",
                    "message", "Account not found"
                );
            }
            
            // Refresh token
            Map<String, Object> refreshResult = refreshToken(account);
            
            if ("success".equals(refreshResult.get("status"))) {
                account.setAccessToken((String) refreshResult.get("accessToken"));
                if (refreshResult.get("refreshToken") != null) {
                    account.setRefreshToken((String) refreshResult.get("refreshToken"));
                }
                if (refreshResult.get("expiresAt") != null) {
                    account.setTokenExpiresAt((LocalDateTime) refreshResult.get("expiresAt"));
                }
                account.setSyncStatus("ACTIVE");
                account.setErrorMessage(null);
                socialMediaAccountRepository.save(account);
                
                logger.info("✅ Token refreshed successfully for account: {}", accountId);
                
                return Map.of(
                    "status", "success",
                    "message", "Token refreshed successfully"
                );
            } else {
                account.setSyncStatus("ERROR");
                account.setErrorMessage((String) refreshResult.get("message"));
                socialMediaAccountRepository.save(account);
                
                return refreshResult;
            }
            
        } catch (Exception e) {
            logger.error("❌ Failed to refresh token for account {}: {}", accountId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to refresh token: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // TOKEN MANAGEMENT
    // =====================================================
    
    /**
     * Check and refresh expiring tokens
     */
    public Map<String, Object> checkAndRefreshExpiringTokens() {
        logger.info("🔄 Checking for expiring tokens");
        
        try {
            LocalDateTime expiryThreshold = LocalDateTime.now().plusHours(1);
            List<SocialMediaAccount> expiringAccounts = socialMediaAccountRepository.findAccountsWithExpiringTokens(expiryThreshold);
            
            int refreshedCount = 0;
            int errorCount = 0;
            List<Map<String, Object>> results = new ArrayList<>();
            
            for (SocialMediaAccount account : expiringAccounts) {
                try {
                    Map<String, Object> result = refreshToken(account);
                    
                    if ("success".equals(result.get("status"))) {
                        account.setAccessToken((String) result.get("accessToken"));
                        if (result.get("refreshToken") != null) {
                            account.setRefreshToken((String) result.get("refreshToken"));
                        }
                        if (result.get("expiresAt") != null) {
                            account.setTokenExpiresAt((LocalDateTime) result.get("expiresAt"));
                        }
                        account.setSyncStatus("ACTIVE");
                        account.setErrorMessage(null);
                        refreshedCount++;
                    } else {
                        account.setSyncStatus("ERROR");
                        account.setErrorMessage((String) result.get("message"));
                        errorCount++;
                    }
                    
                    socialMediaAccountRepository.save(account);
                    
                    results.add(Map.of(
                        "accountId", account.getId(),
                        "platform", account.getPlatform(),
                        "status", result.get("status"),
                        "message", result.get("message")
                    ));
                    
                } catch (Exception e) {
                    logger.error("Failed to refresh token for account {}: {}", account.getId(), e.getMessage());
                    errorCount++;
                    
                    results.add(Map.of(
                        "accountId", account.getId(),
                        "platform", account.getPlatform(),
                        "status", "error",
                        "message", e.getMessage()
                    ));
                }
            }
            
            logger.info("✅ Token refresh completed: {} refreshed, {} errors", refreshedCount, errorCount);
            
            return Map.of(
                "status", "success",
                "totalChecked", expiringAccounts.size(),
                "refreshedCount", refreshedCount,
                "errorCount", errorCount,
                "results", results
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to check expiring tokens: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to check expiring tokens: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // HELPER METHODS
    // =====================================================
    
    private String generateState(String tenantId, String platform) {
        String stateData = tenantId + ":" + platform + ":" + System.currentTimeMillis();
        return Base64.getEncoder().encodeToString(stateData.getBytes());
    }
    
    private Map<String, String> parseState(String state) {
        try {
            String decoded = new String(Base64.getDecoder().decode(state));
            String[] parts = decoded.split(":");
            
            return Map.of(
                "tenantId", parts[0],
                "platform", parts[1],
                "timestamp", parts[2]
            );
        } catch (Exception e) {
            return Map.of();
        }
    }
    
    private String buildFacebookAuthUrl(String state, Map<String, Object> tenantConfig) {
        String clientId = (String) tenantConfig.get("appId");
        String redirectUri = (String) tenantConfig.get("redirectUri");
        String scope = (String) tenantConfig.getOrDefault("scope", "pages_manage_posts,pages_read_engagement,leads_retrieval,business_management");
        String apiVersion = (String) tenantConfig.getOrDefault("apiVersion", "v18.0");
        
        return String.format(
            "https://www.facebook.com/%s/dialog/oauth?client_id=%s&redirect_uri=%s&scope=%s&state=%s&response_type=code",
            apiVersion, clientId, redirectUri, scope, state
        );
    }
    
    private String buildLinkedInAuthUrl(String state, Map<String, Object> tenantConfig) {
        String clientId = (String) tenantConfig.get("clientId");
        String redirectUri = (String) tenantConfig.get("redirectUri");
        String scope = (String) tenantConfig.getOrDefault("scope", "r_liteprofile,r_emailaddress,w_member_social,r_organization_social");
        
        return String.format(
            "https://www.linkedin.com/oauth/v2/authorization?response_type=code&client_id=%s&redirect_uri=%s&scope=%s&state=%s",
            clientId, redirectUri, scope, state
        );
    }
    
    private String buildTwitterAuthUrl(String state, Map<String, Object> tenantConfig) {
        String clientId = (String) tenantConfig.get("clientId");
        String redirectUri = (String) tenantConfig.get("redirectUri");
        String scope = (String) tenantConfig.getOrDefault("scope", "tweet.read,tweet.write,users.read,offline.access");
        
        return String.format(
            "https://twitter.com/i/oauth2/authorize?response_type=code&client_id=%s&redirect_uri=%s&scope=%s&state=%s&code_challenge=challenge&code_challenge_method=plain",
            clientId, redirectUri, scope, state
        );
    }
    
    private String buildInstagramAuthUrl(String state, Map<String, Object> tenantConfig) {
        String clientId = (String) tenantConfig.get("clientId");
        String redirectUri = (String) tenantConfig.get("redirectUri");
        String scope = (String) tenantConfig.getOrDefault("scope", "user_profile,user_media");
        
        return String.format(
            "https://api.instagram.com/oauth/authorize?client_id=%s&redirect_uri=%s&scope=%s&response_type=code&state=%s",
            clientId, redirectUri, scope, state
        );
    }
    
    private Map<String, Object> exchangeCodeForToken(String platform, String code) {
        // Implementation would make HTTP requests to platform OAuth endpoints
        // This is a mock implementation
        return Map.of(
            "status", "success",
            "accessToken", "mock_access_token_" + platform,
            "refreshToken", "mock_refresh_token_" + platform,
            "expiresIn", 3600,
            "scope", "mock_scope"
        );
    }
    
    private Map<String, Object> getAccountInfo(String platform, String accessToken) {
        // Implementation would make HTTP requests to platform APIs
        // This is a mock implementation
        return Map.of(
            "status", "success",
            "accountId", "mock_account_id_" + platform,
            "accountName", "Mock Account " + platform,
            "accountUsername", "mock_user_" + platform,
            "accountEmail", "mock@example.com",
            "isVerified", true,
            "followerCount", 1000L,
            "profilePictureUrl", "https://example.com/profile.jpg"
        );
    }
    
    private SocialMediaAccount createOrUpdateAccount(String tenantId, String platform, 
                                                   Map<String, Object> tokenData, 
                                                   Map<String, Object> accountInfo) {
        String accountId = (String) accountInfo.get("accountId");
        
        Optional<SocialMediaAccount> existingAccount = socialMediaAccountRepository
            .findByTenantIdAndPlatformAndAccountId(tenantId, platform, accountId);
        
        SocialMediaAccount account;
        if (existingAccount.isPresent()) {
            account = existingAccount.get();
        } else {
            account = new SocialMediaAccount(tenantId, platform, accountId);
        }
        
        // Update token data
        account.setAccessToken((String) tokenData.get("accessToken"));
        account.setRefreshToken((String) tokenData.get("refreshToken"));
        account.setScope((String) tokenData.get("scope"));
        
        Integer expiresIn = (Integer) tokenData.get("expiresIn");
        if (expiresIn != null) {
            account.setTokenExpiresAt(LocalDateTime.now().plusSeconds(expiresIn));
        }
        
        // Update account info
        account.setAccountName((String) accountInfo.get("accountName"));
        account.setAccountUsername((String) accountInfo.get("accountUsername"));
        account.setAccountEmail((String) accountInfo.get("accountEmail"));
        account.setIsVerified((Boolean) accountInfo.getOrDefault("isVerified", false));
        account.setFollowerCount((Long) accountInfo.get("followerCount"));
        account.setProfilePictureUrl((String) accountInfo.get("profilePictureUrl"));
        
        // Set status
        account.setIsActive(true);
        account.setSyncStatus("ACTIVE");
        account.setLastSyncAt(LocalDateTime.now());
        account.setErrorMessage(null);
        
        return socialMediaAccountRepository.save(account);
    }
    
    private void revokeAccountTokens(SocialMediaAccount account) {
        // Implementation would make HTTP requests to revoke tokens
        logger.info("Revoking tokens for account: {} ({})", account.getPlatform(), account.getAccountId());
    }
    
    private Map<String, Object> refreshToken(SocialMediaAccount account) {
        // Implementation would make HTTP requests to refresh tokens
        // This is a mock implementation
        return Map.of(
            "status", "success",
            "accessToken", "new_access_token_" + account.getPlatform(),
            "expiresAt", LocalDateTime.now().plusHours(1)
        );
    }
}
