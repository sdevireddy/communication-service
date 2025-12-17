package com.zen.communication.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.zen.communication.config.TenantContext;
import com.zen.communication.dto.SocialMediaLeadData;
import com.zen.communication.repository.SocialMediaLeadRepository;
import com.zen.entities.tenant.SocialMediaLead;

@Service
public class LeadIntegrationService {
    
    private static final Logger logger = LoggerFactory.getLogger(LeadIntegrationService.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Autowired
    private SocialMediaLeadRepository socialMediaLeadRepository;
    
    @Autowired
    private WorkflowTriggerService workflowTriggerService;
    
    // CRM Service URL - should be configurable
    private static final String CRM_SERVICE_URL = "http://localhost:8082"; // notify service
    
    /**
     * Process incoming lead from social media platforms
     */
    public Map<String, Object> processSocialMediaLead(SocialMediaLeadData leadData) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🎯 Processing social media lead for tenant: {}", tenantId);
        
        try {
            // 1. Save social media lead record
            SocialMediaLead socialLead = saveSocialMediaLead(leadData);
            
            // 2. Create CRM lead
            Map<String, Object> crmLead = createCRMLead(leadData);
            
            // 3. Link social lead to CRM lead
            socialLead.setCrmLeadId((Long) crmLead.get("id"));
            socialMediaLeadRepository.save(socialLead);
            
            // 4. Trigger lead workflows
            triggerLeadWorkflows(crmLead, leadData);
            
            // 5. Send notifications
            sendLeadNotifications(crmLead, leadData);
            
            logger.info("✅ Successfully processed social media lead: {}", crmLead.get("id"));
            
            return Map.of(
                "status", "success",
                "socialLeadId", socialLead.getId(),
                "crmLeadId", crmLead.get("id"),
                "message", "Lead processed successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to process social media lead: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to process lead: " + e.getMessage()
            );
        }
    }
    
    /**
     * Create lead in CRM system
     */
    private Map<String, Object> createCRMLead(SocialMediaLeadData leadData) {
        String tenantId = TenantContext.getCurrentTenant();
        
        // Prepare CRM lead data
        Map<String, Object> crmLeadData = new HashMap<>();
        crmLeadData.put("firstName", extractFirstName(leadData.getName()));
        crmLeadData.put("lastName", extractLastName(leadData.getName()));
        crmLeadData.put("email", leadData.getEmail());
        crmLeadData.put("phone", leadData.getPhone());
        crmLeadData.put("company", leadData.getCompany());
        crmLeadData.put("source", "Social Media - " + leadData.getPlatform());
        crmLeadData.put("campaign", leadData.getCampaignName());
        crmLeadData.put("status", "NEW");
        crmLeadData.put("leadScore", calculateLeadScore(leadData));
        crmLeadData.put("notes", "Lead generated from " + leadData.getPlatform() + " campaign: " + leadData.getCampaignName());
        
        // Add custom fields from social media
        if (leadData.getCustomFields() != null) {
            crmLeadData.putAll(leadData.getCustomFields());
        }
        
        // Set headers for CRM API call
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Tenant-ID", tenantId);
        headers.set("Authorization", "Bearer " + getServiceToken());
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(crmLeadData, headers);
        
        try {
            // Call CRM service to create lead
            ResponseEntity<Map> response = restTemplate.postForEntity(
                CRM_SERVICE_URL + "/api/leads", 
                request, 
                Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            } else {
                throw new RuntimeException("Failed to create CRM lead: " + response.getStatusCode());
            }
            
        } catch (Exception e) {
            logger.error("Failed to create CRM lead: {}", e.getMessage());
            throw new RuntimeException("CRM integration failed", e);
        }
    }
    
    /**
     * Save social media lead record
     */
    private SocialMediaLead saveSocialMediaLead(SocialMediaLeadData leadData) {
        SocialMediaLead socialLead = new SocialMediaLead();
        socialLead.setTenantId(TenantContext.getCurrentTenant());
        socialLead.setPlatform(leadData.getPlatform());
        socialLead.setPlatformLeadId(leadData.getPlatformLeadId());
        socialLead.setCampaignId(leadData.getCampaignId());
        socialLead.setCampaignName(leadData.getCampaignName());
        socialLead.setName(leadData.getName());
        socialLead.setEmail(leadData.getEmail());
        socialLead.setPhone(leadData.getPhone());
        socialLead.setCompany(leadData.getCompany());
        socialLead.setLeadScore(calculateLeadScore(leadData));
        socialLead.setStatus("IMPORTED");
        socialLead.setRawData(convertMapToJsonString(leadData.getRawData()));
        socialLead.setCreatedAt(LocalDateTime.now());
        
        return socialMediaLeadRepository.save(socialLead);
    }
    
    /**
     * Calculate lead score based on social media data
     */
    private int calculateLeadScore(SocialMediaLeadData leadData) {
        int score = 50; // Base score
        
        // Platform scoring
        switch (leadData.getPlatform().toLowerCase()) {
            case "linkedin":
                score += 20; // LinkedIn leads typically higher quality
                break;
            case "facebook":
                score += 15;
                break;
            case "instagram":
                score += 10;
                break;
            case "twitter":
                score += 10;
                break;
        }
        
        // Company information
        if (leadData.getCompany() != null && !leadData.getCompany().isEmpty()) {
            score += 15;
        }
        
        // Phone number provided
        if (leadData.getPhone() != null && !leadData.getPhone().isEmpty()) {
            score += 10;
        }
        
        // Custom field completeness
        if (leadData.getCustomFields() != null && !leadData.getCustomFields().isEmpty()) {
            score += leadData.getCustomFields().size() * 2;
        }
        
        return Math.min(score, 100); // Cap at 100
    }
    
    /**
     * Trigger automated workflows for new lead
     */
    private void triggerLeadWorkflows(Map<String, Object> crmLead, SocialMediaLeadData leadData) {
        try {
            // Trigger welcome workflow
            workflowTriggerService.triggerWorkflow("social_lead_welcome", Map.of(
                "leadId", crmLead.get("id"),
                "platform", leadData.getPlatform(),
                "campaign", leadData.getCampaignName()
            ));
            
            // Trigger lead scoring workflow
            workflowTriggerService.triggerWorkflow("lead_scoring", Map.of(
                "leadId", crmLead.get("id"),
                "initialScore", calculateLeadScore(leadData)
            ));
            
            // Trigger assignment workflow based on lead score
            int leadScore = calculateLeadScore(leadData);
            if (leadScore >= 80) {
                workflowTriggerService.triggerWorkflow("high_priority_lead_assignment", Map.of(
                    "leadId", crmLead.get("id"),
                    "priority", "HIGH"
                ));
            } else if (leadScore >= 60) {
                workflowTriggerService.triggerWorkflow("medium_priority_lead_assignment", Map.of(
                    "leadId", crmLead.get("id"),
                    "priority", "MEDIUM"
                ));
            }
            
        } catch (Exception e) {
            logger.error("Failed to trigger lead workflows: {}", e.getMessage());
            // Don't fail the entire process if workflows fail
        }
    }
    
    /**
     * Send notifications for new lead
     */
    private void sendLeadNotifications(Map<String, Object> crmLead, SocialMediaLeadData leadData) {
        try {
            // Send email notification to sales team
            Map<String, Object> emailData = Map.of(
                "to", getSalesTeamEmails(),
                "subject", "New Lead from " + leadData.getPlatform(),
                "template", "new_social_lead",
                "data", Map.of(
                    "leadName", leadData.getName(),
                    "platform", leadData.getPlatform(),
                    "campaign", leadData.getCampaignName(),
                    "leadScore", calculateLeadScore(leadData),
                    "leadId", String.valueOf(crmLead.get("id"))
                )
            );
            
            // Send via communication service
            sendNotificationEmail(emailData);
            
            // Send WhatsApp notification if configured
            if (isWhatsAppConfigured()) {
                sendWhatsAppNotification(crmLead, leadData);
            }
            
        } catch (Exception e) {
            logger.error("Failed to send lead notifications: {}", e.getMessage());
        }
    }
    
    /**
     * Sync leads from social media platforms
     */
    public Map<String, Object> syncLeadsFromPlatform(String platform, String campaignId, String dateRange) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔄 Syncing leads from {} for tenant: {}", platform, tenantId);
        
        try {
            List<SocialMediaLeadData> leads = new ArrayList<>();
            
            switch (platform.toLowerCase()) {
                case "facebook":
                    leads = syncFacebookLeads(campaignId, dateRange);
                    break;
                case "linkedin":
                    leads = syncLinkedInLeads(campaignId, dateRange);
                    break;
                case "twitter":
                    leads = syncTwitterLeads(campaignId, dateRange);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported platform: " + platform);
            }
            
            int processedCount = 0;
            int errorCount = 0;
            
            for (SocialMediaLeadData leadData : leads) {
                try {
                    // Check if lead already exists
                    if (!leadExists(leadData.getPlatformLeadId(), platform)) {
                        processSocialMediaLead(leadData);
                        processedCount++;
                    }
                } catch (Exception e) {
                    logger.error("Failed to process lead {}: {}", leadData.getPlatformLeadId(), e.getMessage());
                    errorCount++;
                }
            }
            
            return Map.of(
                "status", "success",
                "platform", platform,
                "totalLeads", leads.size(),
                "processedCount", processedCount,
                "errorCount", errorCount,
                "message", String.format("Synced %d leads from %s", processedCount, platform)
            );
            
        } catch (Exception e) {
            logger.error("Failed to sync leads from {}: {}", platform, e.getMessage());
            return Map.of(
                "status", "error",
                "message", "Failed to sync leads: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get lead conversion analytics
     */
    public Map<String, Object> getLeadConversionAnalytics(String dateRange) {
        String tenantId = TenantContext.getCurrentTenant();
        
        try {
            // Parse date range - assuming format "startDate,endDate" or use default range
            String[] dates = parseDateRange(dateRange);
            String startDate = dates[0];
            String endDate = dates[1];
            
            // Get social media leads
            List<SocialMediaLead> socialLeads = socialMediaLeadRepository.findByTenantIdAndDateRange(tenantId, startDate, endDate);
            
            // Get conversion data from CRM
            Map<String, Object> conversionData = getCRMConversionData(socialLeads);
            
            // Calculate analytics
            Map<String, Object> analytics = new HashMap<>();
            analytics.put("totalLeads", socialLeads.size());
            analytics.put("convertedLeads", conversionData.get("convertedCount"));
            analytics.put("conversionRate", calculateConversionRate(socialLeads.size(), (Integer) conversionData.get("convertedCount")));
            analytics.put("platformBreakdown", getPlatformBreakdown(socialLeads));
            analytics.put("campaignPerformance", getCampaignPerformance(socialLeads));
            analytics.put("leadScoreDistribution", getLeadScoreDistribution(socialLeads));
            
            return analytics;
            
        } catch (Exception e) {
            logger.error("Failed to get lead conversion analytics: {}", e.getMessage());
            return Map.of("status", "error", "message", e.getMessage());
        }
    }
    
    // Helper methods
    private String extractFirstName(String fullName) {
        if (fullName == null) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts.length > 0 ? parts[0] : "";
    }
    
    private String extractLastName(String fullName) {
        if (fullName == null) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts.length > 1 ? String.join(" ", Arrays.copyOfRange(parts, 1, parts.length)) : "";
    }
    
    private String getServiceToken() {
        // Implementation to get service-to-service authentication token
        return "service_token_here";
    }
    
    private List<String> getSalesTeamEmails() {
        // Implementation to get sales team email addresses
        return Arrays.asList("sales@company.com");
    }
    
    private boolean leadExists(String platformLeadId, String platform) {
        return socialMediaLeadRepository.existsByPlatformLeadIdAndPlatform(platformLeadId, platform);
    }
    
    private List<SocialMediaLeadData> syncFacebookLeads(String campaignId, String dateRange) {
        // Implementation to sync Facebook leads
        return new ArrayList<>();
    }
    
    private List<SocialMediaLeadData> syncLinkedInLeads(String campaignId, String dateRange) {
        // Implementation to sync LinkedIn leads
        return new ArrayList<>();
    }
    
    private List<SocialMediaLeadData> syncTwitterLeads(String campaignId, String dateRange) {
        // Implementation to sync Twitter leads
        return new ArrayList<>();
    }
    
    private void sendNotificationEmail(Map<String, Object> emailData) {
        // Implementation to send notification email
    }
    
    private boolean isWhatsAppConfigured() {
        // Check if WhatsApp is configured for tenant
        return true;
    }
    
    private void sendWhatsAppNotification(Map<String, Object> crmLead, SocialMediaLeadData leadData) {
        // Implementation to send WhatsApp notification
    }
    
    private Map<String, Object> getCRMConversionData(List<SocialMediaLead> socialLeads) {
        // Implementation to get conversion data from CRM
        return Map.of("convertedCount", 0);
    }
    
    private double calculateConversionRate(int totalLeads, int convertedLeads) {
        return totalLeads > 0 ? (double) convertedLeads / totalLeads * 100 : 0.0;
    }
    
    private Map<String, Object> getPlatformBreakdown(List<SocialMediaLead> leads) {
        // Implementation to get platform breakdown
        return new HashMap<>();
    }
    
    private Map<String, Object> getCampaignPerformance(List<SocialMediaLead> leads) {
        // Implementation to get campaign performance
        return new HashMap<>();
    }
    
    private Map<String, Object> getLeadScoreDistribution(List<SocialMediaLead> leads) {
        // Implementation to get lead score distribution
        return new HashMap<>();
    }
    
    private String[] parseDateRange(String dateRange) {
        if (dateRange == null || dateRange.isEmpty()) {
            // Default to last 30 days
            return new String[]{"2024-01-01", "2024-12-31"};
        }
        
        if (dateRange.contains(",")) {
            String[] parts = dateRange.split(",");
            return new String[]{parts[0].trim(), parts[1].trim()};
        }
        
        // If single date provided, use it as end date with 30 days before as start
        return new String[]{"2024-01-01", dateRange.trim()};
    }
    
    private String convertMapToJsonString(Map<String, Object> map) {
        if (map == null) {
            return "{}";
        }
        
        try {
            // Simple JSON conversion - for production use Jackson ObjectMapper
            StringBuilder json = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!first) {
                    json.append(",");
                }
                json.append("\"").append(entry.getKey()).append("\":");
                Object value = entry.getValue();
                if (value == null) {
                    json.append("null");
                } else if (value instanceof String) {
                    json.append("\"").append(value.toString().replace("\"", "\\\"")).append("\"");
                } else {
                    json.append("\"").append(value.toString()).append("\"");
                }
                first = false;
            }
            json.append("}");
            return json.toString();
        } catch (Exception e) {
            logger.error("Failed to convert map to JSON: {}", e.getMessage());
            return "{}";
        }
    }
}
