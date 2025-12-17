package com.zen.communication.controller;

import com.zen.communication.service.WhatsAppTenantService;
import com.zen.communication.config.TenantContext;
import com.zen.communication.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/communi/whatsapp-enhanced")
@CrossOrigin(origins = "*")
public class EnhancedWhatsAppController {

    private static final Logger logger = LoggerFactory.getLogger(EnhancedWhatsAppController.class);

    @Autowired
    private WhatsAppTenantService whatsAppService;

    /**
     * Send a simple WhatsApp message
     */
    @PostMapping("/{entityType}/{entityId}/send")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendMessage(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /whatsapp-enhanced/{}/{}/send - Sending WhatsApp message | Tenant: {}", 
                   entityType, entityId, tenantId);
        
        try {
            String to = (String) request.get("to");
            String message = (String) request.get("message");
            Long userId = request.get("userId") != null ? 
                Long.valueOf(request.get("userId").toString()) : null;
            
            Map<String, Object> response = whatsAppService.sendMessage(
                to, message, entityType, entityId, userId);
            
            logger.info("✅ WhatsApp message sent successfully to {}", to);
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to send WhatsApp message: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to send WhatsApp message: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Send a template-based WhatsApp message
     */
    @PostMapping("/{entityType}/{entityId}/send-template")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendTemplateMessage(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /whatsapp-enhanced/{}/{}/send-template - Sending template message | Tenant: {}", 
                   entityType, entityId, tenantId);
        
        try {
            String to = (String) request.get("to");
            String templateName = (String) request.get("templateName");
            @SuppressWarnings("unchecked")
            Map<String, Object> parameters = (Map<String, Object>) request.get("parameters");
            Long userId = request.get("userId") != null ? 
                Long.valueOf(request.get("userId").toString()) : null;
            
            Map<String, Object> response = whatsAppService.sendTemplateMessage(
                to, templateName, parameters, entityType, entityId, userId);
            
            logger.info("✅ WhatsApp template message sent successfully to {}", to);
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to send WhatsApp template message: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to send template message: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Send bulk WhatsApp messages
     */
    @PostMapping("/bulk-send")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendBulkMessages(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /whatsapp-enhanced/bulk-send - Sending bulk WhatsApp messages | Tenant: {}", tenantId);
        
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> messageRequests = (List<Map<String, Object>>) request.get("messages");
            Long userId = request.get("userId") != null ? 
                Long.valueOf(request.get("userId").toString()) : null;
            
            CompletableFuture<Map<String, Object>> futureResponse = 
                whatsAppService.sendBulkMessages(messageRequests, userId);
            
            // For async operation, return immediate response
            Map<String, Object> response = Map.of(
                "status", "accepted",
                "message", "Bulk message sending initiated",
                "totalMessages", messageRequests.size(),
                "estimatedCompletionTime", "2-5 minutes"
            );
            
            logger.info("✅ Bulk WhatsApp message sending initiated for {} messages", messageRequests.size());
            return ResponseEntity.accepted().body(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to initiate bulk WhatsApp messaging: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to initiate bulk messaging: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Get WhatsApp messages for an entity with advanced filtering
     */
    @GetMapping("/{entityType}/{entityId}/messages")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMessages(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /whatsapp-enhanced/{}/{}/messages - Getting WhatsApp messages | Tenant: {}", 
                   entityType, entityId, tenantId);
        
        try {
            Map<String, Object> response;
            
            if (direction != null || status != null || fromDate != null || toDate != null) {
                response = whatsAppService.getMessagesWithFilters(
                    entityType, entityId, direction, status, fromDate, toDate, page, size);
            } else {
                List<Map<String, Object>> messages = whatsAppService.getMessages(entityType, entityId);
                response = Map.of(
                    "messages", messages,
                    "totalCount", messages.size(),
                    "page", page,
                    "size", size
                );
            }
            
            logger.info("📱 Found {} WhatsApp messages for {} {}", 
                       ((List<?>) response.get("messages")).size(), entityType, entityId);
            
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to get WhatsApp messages: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to get messages: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Get message delivery status
     */
    @GetMapping("/messages/{externalId}/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMessageStatus(
            @PathVariable String externalId,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /whatsapp-enhanced/messages/{}/status - Getting message status | Tenant: {}", 
                   externalId, tenantId);
        
        try {
            Map<String, Object> response = whatsAppService.getMessageStatus(externalId);
            
            logger.info("✅ Retrieved status for message {}", externalId);
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to get message status: {}", e.getMessage());
            return ResponseEntity.status(404).body(
                ApiResponse.failure(404, "Message not found: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Configure WhatsApp Business API with validation
     */
    @PostMapping("/config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveConfig(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /whatsapp-enhanced/config - Saving WhatsApp config | Tenant: {}", tenantId);
        
        try {
            String accessToken = (String) request.get("accessToken");
            String phoneNumberId = (String) request.get("phoneNumberId");
            String businessAccountId = (String) request.get("businessAccountId");
            String phoneNumber = (String) request.get("phoneNumber");
            String displayName = (String) request.get("displayName");
            
            Map<String, Object> response = whatsAppService.saveConfig(
                accessToken, phoneNumberId, businessAccountId, phoneNumber, displayName, tenantId);
            
            logger.info("✅ WhatsApp config saved successfully");
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to save WhatsApp config: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to save configuration: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Get current WhatsApp configuration
     */
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConfig(HttpServletRequest httpRequest) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /whatsapp-enhanced/config - Getting WhatsApp config | Tenant: {}", tenantId);
        
        try {
            Map<String, Object> response = whatsAppService.getConfig();
            
            logger.info("✅ Retrieved WhatsApp config");
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to get WhatsApp config: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to get configuration: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Test WhatsApp configuration
     */
    @PostMapping("/config/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testConfig(HttpServletRequest httpRequest) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /whatsapp-enhanced/config/test - Testing WhatsApp config | Tenant: {}", tenantId);
        
        try {
            Map<String, Object> response = whatsAppService.testConfig();
            
            logger.info("✅ WhatsApp config test completed");
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ WhatsApp config test failed: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Configuration test failed: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Get comprehensive communication statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCommunicationStats(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /whatsapp-enhanced/stats - Getting communication stats | Tenant: {} | Period: {} to {}", 
                   tenantId, fromDate, toDate);
        
        try {
            Map<String, Object> response = whatsAppService.getCommunicationStats(fromDate, toDate);
            
            logger.info("✅ Retrieved communication stats");
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to get communication stats: {}", e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to get statistics: " + e.getMessage(), 
                                  httpRequest.getRequestURI()));
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /whatsapp-enhanced/health - Health check | Tenant: {}", tenantId);
        
        try {
            Map<String, Object> config = whatsAppService.getConfig();
            boolean isConfigured = (Boolean) config.get("configured");
            
            Map<String, Object> health = Map.of(
                "status", isConfigured ? "healthy" : "not_configured",
                "service", "Enhanced WhatsApp Communication Service",
                "tenant", tenantId,
                "configured", isConfigured,
                "timestamp", LocalDateTime.now()
            );
            
            return ResponseEntity.ok(health);
            
        } catch (Exception e) {
            logger.error("❌ Health check failed: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                "status", "unhealthy",
                "error", e.getMessage(),
                "timestamp", LocalDateTime.now()
            ));
        }
    }
}