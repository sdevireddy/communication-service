package com.zen.communication.service;

import com.zen.communication.config.TenantContext;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Webhook Management Service
 * Manages webhooks for various platforms and handles incoming webhook events
 */
@Service
public class WebhookManagementService {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookManagementService.class);
    
    // In-memory storage for demo purposes - would use database in production
    private final Map<String, Map<String, Object>> webhooks = new ConcurrentHashMap<>();
    private final Map<String, List<Map<String, Object>>> webhookEvents = new ConcurrentHashMap<>();
    
    // =====================================================
    // WEBHOOK REGISTRATION
    // =====================================================
    
    /**
     * Register a webhook for a platform
     */
    public Map<String, Object> registerWebhook(Map<String, Object> webhookRequest) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔗 Registering webhook for tenant: {}", tenantId);
        
        try {
            String webhookId = generateWebhookId();
            String platform = (String) webhookRequest.get("platform");
            String url = (String) webhookRequest.get("url");
            String secret = (String) webhookRequest.get("secret");
            
            Map<String, Object> webhook = new HashMap<>();
            webhook.put("id", webhookId);
            webhook.put("tenantId", tenantId);
            webhook.put("platform", platform);
            webhook.put("url", url);
            webhook.put("secret", secret);
            webhook.put("events", webhookRequest.get("events"));
            webhook.put("isActive", true);
            webhook.put("createdAt", LocalDateTime.now());
            webhook.put("lastTriggered", null);
            webhook.put("successCount", 0);
            webhook.put("failureCount", 0);
            
            webhooks.put(webhookId, webhook);
            
            logger.info("✅ Webhook registered successfully: {} for platform: {}", webhookId, platform);
            
            return Map.of(
                "status", "success",
                "webhookId", webhookId,
                "webhook", webhook,
                "message", "Webhook registered successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to register webhook: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to register webhook: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get all webhooks for current tenant
     */
    public Map<String, Object> getWebhooks() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📋 Getting webhooks for tenant: {}", tenantId);
        
        try {
            List<Map<String, Object>> tenantWebhooks = webhooks.values().stream()
                .filter(webhook -> tenantId.equals(webhook.get("tenantId")))
                .toList();
            
            // Group by platform
            Map<String, List<Map<String, Object>>> webhooksByPlatform = new HashMap<>();
            for (Map<String, Object> webhook : tenantWebhooks) {
                String platform = (String) webhook.get("platform");
                webhooksByPlatform.computeIfAbsent(platform, k -> new ArrayList<>()).add(webhook);
            }
            
            return Map.of(
                "status", "success",
                "webhooks", tenantWebhooks,
                "webhooksByPlatform", webhooksByPlatform,
                "totalWebhooks", tenantWebhooks.size()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get webhooks: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get webhooks: " + e.getMessage()
            );
        }
    }
    
    /**
     * Update webhook configuration
     */
    public Map<String, Object> updateWebhook(String webhookId, Map<String, Object> updates) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📝 Updating webhook: {} for tenant: {}", webhookId, tenantId);
        
        try {
            Map<String, Object> webhook = webhooks.get(webhookId);
            
            if (webhook == null || !tenantId.equals(webhook.get("tenantId"))) {
                return Map.of(
                    "status", "error",
                    "message", "Webhook not found"
                );
            }
            
            // Update allowed fields
            if (updates.containsKey("url")) {
                webhook.put("url", updates.get("url"));
            }
            if (updates.containsKey("secret")) {
                webhook.put("secret", updates.get("secret"));
            }
            if (updates.containsKey("events")) {
                webhook.put("events", updates.get("events"));
            }
            if (updates.containsKey("isActive")) {
                webhook.put("isActive", updates.get("isActive"));
            }
            
            webhook.put("updatedAt", LocalDateTime.now());
            
            logger.info("✅ Webhook updated successfully: {}", webhookId);
            
            return Map.of(
                "status", "success",
                "webhookId", webhookId,
                "webhook", webhook,
                "message", "Webhook updated successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to update webhook {}: {}", webhookId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to update webhook: " + e.getMessage()
            );
        }
    }
    
    /**
     * Delete a webhook
     */
    public Map<String, Object> deleteWebhook(String webhookId) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🗑️ Deleting webhook: {} for tenant: {}", webhookId, tenantId);
        
        try {
            Map<String, Object> webhook = webhooks.get(webhookId);
            
            if (webhook == null || !tenantId.equals(webhook.get("tenantId"))) {
                return Map.of(
                    "status", "error",
                    "message", "Webhook not found"
                );
            }
            
            webhooks.remove(webhookId);
            webhookEvents.remove(webhookId);
            
            logger.info("✅ Webhook deleted successfully: {}", webhookId);
            
            return Map.of(
                "status", "success",
                "message", "Webhook deleted successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to delete webhook {}: {}", webhookId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to delete webhook: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // WEBHOOK EVENT HANDLING
    // =====================================================
    
    /**
     * Process incoming webhook event
     */
    public Map<String, Object> processWebhookEvent(String platform, Map<String, Object> payload, String signature) {
        logger.info("📨 Processing webhook event from platform: {}", platform);
        
        try {
            // Find webhooks for this platform
            List<Map<String, Object>> platformWebhooks = webhooks.values().stream()
                .filter(webhook -> platform.equals(webhook.get("platform")))
                .filter(webhook -> Boolean.TRUE.equals(webhook.get("isActive")))
                .toList();
            
            if (platformWebhooks.isEmpty()) {
                logger.warn("⚠️ No active webhooks found for platform: {}", platform);
                return Map.of(
                    "status", "warning",
                    "message", "No active webhooks found for platform: " + platform
                );
            }
            
            List<Map<String, Object>> processedEvents = new ArrayList<>();
            
            for (Map<String, Object> webhook : platformWebhooks) {
                try {
                    // Verify signature if provided
                    if (signature != null && !verifyWebhookSignature(webhook, payload, signature)) {
                        logger.warn("⚠️ Invalid webhook signature for webhook: {}", webhook.get("id"));
                        continue;
                    }
                    
                    // Process the event
                    Map<String, Object> eventResult = processEventForWebhook(webhook, payload);
                    processedEvents.add(eventResult);
                    
                    // Update webhook statistics
                    updateWebhookStats(webhook, "success".equals(eventResult.get("status")));
                    
                } catch (Exception e) {
                    logger.error("❌ Failed to process event for webhook {}: {}", webhook.get("id"), e.getMessage());
                    updateWebhookStats(webhook, false);
                }
            }
            
            return Map.of(
                "status", "success",
                "platform", platform,
                "processedEvents", processedEvents,
                "message", "Webhook events processed successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to process webhook event from {}: {}", platform, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to process webhook event: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get webhook event history
     */
    public Map<String, Object> getWebhookEvents(String webhookId, int limit) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📋 Getting webhook events for: {} (tenant: {})", webhookId, tenantId);
        
        try {
            Map<String, Object> webhook = webhooks.get(webhookId);
            
            if (webhook == null || !tenantId.equals(webhook.get("tenantId"))) {
                return Map.of(
                    "status", "error",
                    "message", "Webhook not found"
                );
            }
            
            List<Map<String, Object>> events = webhookEvents.getOrDefault(webhookId, new ArrayList<>());
            
            // Limit results
            List<Map<String, Object>> limitedEvents = events.stream()
                .sorted((e1, e2) -> ((LocalDateTime) e2.get("timestamp")).compareTo((LocalDateTime) e1.get("timestamp")))
                .limit(limit)
                .toList();
            
            return Map.of(
                "status", "success",
                "webhookId", webhookId,
                "events", limitedEvents,
                "totalEvents", events.size()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get webhook events for {}: {}", webhookId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get webhook events: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // PLATFORM-SPECIFIC HANDLERS
    // =====================================================
    
    /**
     * Handle Facebook webhook events
     */
    public Map<String, Object> handleFacebookWebhook(Map<String, Object> payload) {
        logger.info("📘 Handling Facebook webhook event");
        
        try {
            String eventType = extractEventType(payload, "facebook");
            
            switch (eventType) {
                case "leadgen":
                    return handleFacebookLeadGenEvent(payload);
                case "page":
                    return handleFacebookPageEvent(payload);
                case "messaging":
                    return handleFacebookMessagingEvent(payload);
                default:
                    logger.info("ℹ️ Unhandled Facebook event type: {}", eventType);
                    return Map.of("status", "ignored", "eventType", eventType);
            }
            
        } catch (Exception e) {
            logger.error("❌ Failed to handle Facebook webhook: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to handle Facebook webhook: " + e.getMessage()
            );
        }
    }
    
    /**
     * Handle LinkedIn webhook events
     */
    public Map<String, Object> handleLinkedInWebhook(Map<String, Object> payload) {
        logger.info("💼 Handling LinkedIn webhook event");
        
        try {
            String eventType = extractEventType(payload, "linkedin");
            
            switch (eventType) {
                case "lead":
                    return handleLinkedInLeadEvent(payload);
                case "company_update":
                    return handleLinkedInCompanyEvent(payload);
                default:
                    logger.info("ℹ️ Unhandled LinkedIn event type: {}", eventType);
                    return Map.of("status", "ignored", "eventType", eventType);
            }
            
        } catch (Exception e) {
            logger.error("❌ Failed to handle LinkedIn webhook: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to handle LinkedIn webhook: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // HELPER METHODS
    // =====================================================
    
    private String generateWebhookId() {
        return "webhook_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }
    
    private boolean verifyWebhookSignature(Map<String, Object> webhook, Map<String, Object> payload, String signature) {
        // Implementation would verify HMAC signature using webhook secret
        // This is a simplified version
        String secret = (String) webhook.get("secret");
        return secret != null && !secret.isEmpty();
    }
    
    private Map<String, Object> processEventForWebhook(Map<String, Object> webhook, Map<String, Object> payload) {
        String webhookId = (String) webhook.get("id");
        String platform = (String) webhook.get("platform");
        
        // Create event record
        Map<String, Object> event = Map.of(
            "webhookId", webhookId,
            "platform", platform,
            "payload", payload,
            "timestamp", LocalDateTime.now(),
            "processed", true
        );
        
        // Store event
        webhookEvents.computeIfAbsent(webhookId, k -> new ArrayList<>()).add(event);
        
        // Process based on platform
        switch (platform.toLowerCase()) {
            case "facebook":
                return handleFacebookWebhook(payload);
            case "linkedin":
                return handleLinkedInWebhook(payload);
            case "whatsapp":
                return handleWhatsAppWebhook(payload);
            default:
                return Map.of("status", "success", "message", "Event logged");
        }
    }
    
    private void updateWebhookStats(Map<String, Object> webhook, boolean success) {
        webhook.put("lastTriggered", LocalDateTime.now());
        
        if (success) {
            int successCount = (Integer) webhook.getOrDefault("successCount", 0);
            webhook.put("successCount", successCount + 1);
        } else {
            int failureCount = (Integer) webhook.getOrDefault("failureCount", 0);
            webhook.put("failureCount", failureCount + 1);
        }
    }
    
    private String extractEventType(Map<String, Object> payload, String platform) {
        // Extract event type based on platform-specific payload structure
        switch (platform) {
            case "facebook":
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> entry = (List<Map<String, Object>>) payload.get("entry");
                if (entry != null && !entry.isEmpty()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> changes = (Map<String, Object>) entry.get(0).get("changes");
                    if (changes != null) {
                        return (String) changes.get("field");
                    }
                }
                break;
            case "linkedin":
                return (String) payload.get("eventType");
            default:
                return "unknown";
        }
        return "unknown";
    }
    
    private Map<String, Object> handleFacebookLeadGenEvent(Map<String, Object> payload) {
        logger.info("📋 Processing Facebook lead generation event");
        // Implementation would extract lead data and create lead in CRM
        return Map.of("status", "success", "message", "Facebook lead processed");
    }
    
    private Map<String, Object> handleFacebookPageEvent(Map<String, Object> payload) {
        logger.info("📄 Processing Facebook page event");
        return Map.of("status", "success", "message", "Facebook page event processed");
    }
    
    private Map<String, Object> handleFacebookMessagingEvent(Map<String, Object> payload) {
        logger.info("💬 Processing Facebook messaging event");
        return Map.of("status", "success", "message", "Facebook message processed");
    }
    
    private Map<String, Object> handleLinkedInLeadEvent(Map<String, Object> payload) {
        logger.info("📋 Processing LinkedIn lead event");
        return Map.of("status", "success", "message", "LinkedIn lead processed");
    }
    
    private Map<String, Object> handleLinkedInCompanyEvent(Map<String, Object> payload) {
        logger.info("🏢 Processing LinkedIn company event");
        return Map.of("status", "success", "message", "LinkedIn company event processed");
    }
    
    private Map<String, Object> handleWhatsAppWebhook(Map<String, Object> payload) {
        logger.info("📱 Processing WhatsApp webhook event");
        return Map.of("status", "success", "message", "WhatsApp event processed");
    }
}
