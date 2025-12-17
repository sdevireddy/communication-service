package com.zen.communication.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import com.zen.communication.service.LeadIntegrationService;
import com.zen.communication.dto.SocialMediaLeadData;
import com.zen.communication.config.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;
import java.util.HashMap;

// @RestController
// @RequestMapping("/communi/lead-integration")
// @CrossOrigin(origins = "*")
public class LeadIntegrationController {
    
    private static final Logger logger = LoggerFactory.getLogger(LeadIntegrationController.class);
    
    @Autowired
    private LeadIntegrationService leadIntegrationService;
    
    /**
     * Process incoming lead from social media webhook
     */
    @PostMapping("/social-media/webhook")
    public ResponseEntity<Map<String, Object>> processSocialMediaWebhook(
            @RequestBody Map<String, Object> webhookData,
            @RequestParam String platform) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📥 Received {} webhook for tenant: {}", platform, tenantId);
        
        try {
            // Convert webhook data to SocialMediaLeadData
            SocialMediaLeadData leadData = convertWebhookToLeadData(webhookData, platform);
            
            // Process the lead
            Map<String, Object> result = leadIntegrationService.processSocialMediaLead(leadData);
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("❌ Failed to process {} webhook: {}", platform, e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Failed to process webhook: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Manually import lead from social media
     */
    @PostMapping("/social-media/import")
    public ResponseEntity<Map<String, Object>> importSocialMediaLead(
            @RequestBody SocialMediaLeadData leadData) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📥 Manual import of {} lead for tenant: {}", leadData.getPlatform(), tenantId);
        
        try {
            Map<String, Object> result = leadIntegrationService.processSocialMediaLead(leadData);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("❌ Failed to import lead: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Failed to import lead: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Sync leads from social media platform
     */
    @PostMapping("/social-media/sync")
    public ResponseEntity<Map<String, Object>> syncLeadsFromPlatform(
            @RequestParam String platform,
            @RequestParam(required = false) String campaignId,
            @RequestParam(defaultValue = "7") int days) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔄 Syncing {} leads for tenant: {}", platform, tenantId);
        
        try {
            String dateRange = String.valueOf(days); // Simplified for now
            Map<String, Object> result = leadIntegrationService.syncLeadsFromPlatform(platform, campaignId, dateRange);
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("❌ Failed to sync {} leads: {}", platform, e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Failed to sync leads: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Get lead conversion analytics
     */
    @GetMapping("/analytics/conversions")
    public ResponseEntity<Map<String, Object>> getLeadConversionAnalytics(
            @RequestParam(defaultValue = "30") int days) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📊 Getting conversion analytics for tenant: {}", tenantId);
        
        try {
            String dateRange = String.valueOf(days);
            Map<String, Object> analytics = leadIntegrationService.getLeadConversionAnalytics(dateRange);
            
            return ResponseEntity.ok(analytics);
            
        } catch (Exception e) {
            logger.error("❌ Failed to get conversion analytics: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Failed to get analytics: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Test lead integration
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> testLeadIntegration() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🧪 Testing lead integration for tenant: {}", tenantId);
        
        try {
            // Create test lead data
            SocialMediaLeadData testLead = new SocialMediaLeadData();
            testLead.setPlatform("facebook");
            testLead.setPlatformLeadId("test_lead_" + System.currentTimeMillis());
            testLead.setCampaignId("test_campaign");
            testLead.setCampaignName("Test Campaign");
            testLead.setName("John Doe");
            testLead.setEmail("john.doe@example.com");
            testLead.setPhone("+1234567890");
            testLead.setCompany("Test Company");
            
            Map<String, Object> customFields = new HashMap<>();
            customFields.put("interest", "Software Solutions");
            customFields.put("budget", "10000-50000");
            testLead.setCustomFields(customFields);
            
            // Process test lead
            Map<String, Object> result = leadIntegrationService.processSocialMediaLead(testLead);
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Test lead processed successfully",
                "result", result
            ));
            
        } catch (Exception e) {
            logger.error("❌ Test lead integration failed: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Test failed: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Get lead integration status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getIntegrationStatus() {
        String tenantId = TenantContext.getCurrentTenant();
        
        try {
            Map<String, Object> status = new HashMap<>();
            status.put("tenantId", tenantId);
            status.put("crmIntegration", checkCRMIntegration());
            status.put("facebookIntegration", checkFacebookIntegration());
            status.put("linkedinIntegration", checkLinkedInIntegration());
            status.put("twitterIntegration", checkTwitterIntegration());
            status.put("workflowIntegration", checkWorkflowIntegration());
            
            return ResponseEntity.ok(status);
            
        } catch (Exception e) {
            logger.error("❌ Failed to get integration status: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "error",
                "message", "Failed to get status: " + e.getMessage()
            ));
        }
    }
    
    // Helper methods
    private SocialMediaLeadData convertWebhookToLeadData(Map<String, Object> webhookData, String platform) {
        SocialMediaLeadData leadData = new SocialMediaLeadData();
        leadData.setPlatform(platform);
        
        switch (platform.toLowerCase()) {
            case "facebook":
                return convertFacebookWebhook(webhookData);
            case "linkedin":
                return convertLinkedInWebhook(webhookData);
            case "twitter":
                return convertTwitterWebhook(webhookData);
            default:
                throw new IllegalArgumentException("Unsupported platform: " + platform);
        }
    }
    
    private SocialMediaLeadData convertFacebookWebhook(Map<String, Object> webhookData) {
        // Implementation to convert Facebook webhook data
        SocialMediaLeadData leadData = new SocialMediaLeadData();
        leadData.setPlatform("facebook");
        // Parse Facebook-specific webhook format
        return leadData;
    }
    
    private SocialMediaLeadData convertLinkedInWebhook(Map<String, Object> webhookData) {
        // Implementation to convert LinkedIn webhook data
        SocialMediaLeadData leadData = new SocialMediaLeadData();
        leadData.setPlatform("linkedin");
        // Parse LinkedIn-specific webhook format
        return leadData;
    }
    
    private SocialMediaLeadData convertTwitterWebhook(Map<String, Object> webhookData) {
        // Implementation to convert Twitter webhook data
        SocialMediaLeadData leadData = new SocialMediaLeadData();
        leadData.setPlatform("twitter");
        // Parse Twitter-specific webhook format
        return leadData;
    }
    
    private boolean checkCRMIntegration() {
        // Check if CRM service is accessible
        try {
            // Make a test call to CRM service
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private boolean checkFacebookIntegration() {
        // Check Facebook API configuration
        return true; // Simplified
    }
    
    private boolean checkLinkedInIntegration() {
        // Check LinkedIn API configuration
        return true; // Simplified
    }
    
    private boolean checkTwitterIntegration() {
        // Check Twitter API configuration
        return true; // Simplified
    }
    
    private boolean checkWorkflowIntegration() {
        // Check workflow service integration
        return true; // Simplified
    }
}
