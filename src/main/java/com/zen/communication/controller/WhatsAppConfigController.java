package com.zen.communication.controller;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zen.communication.config.TenantContext;
import com.zen.communication.service.WhatsAppTenantService;

@RestController
@RequestMapping("/communi/whatsapp")
@CrossOrigin(origins = "*")
public class WhatsAppConfigController {
    
    private static final Logger logger = LoggerFactory.getLogger(WhatsAppConfigController.class);
    
    @Autowired
    private WhatsAppTenantService whatsAppService;
    
    @PostMapping("/config/setup")
    public ResponseEntity<Map<String, Object>> setupWhatsApp(@RequestBody Map<String, String> config) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔧 Setting up WhatsApp config for tenant {}", tenantId);
        
        Map<String, Object> result = whatsAppService.saveConfig(
            config.get("accessToken"),
            config.get("phoneNumberId"),
            config.get("businessAccountId"),
            config.get("phoneNumber"),
            config.get("displayName"),
            tenantId
        );
        
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getWhatsAppConfig() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔍 Getting WhatsApp config for tenant {}", tenantId);
        
        Map<String, Object> config = whatsAppService.getConfig();
        return ResponseEntity.ok(config);
    }
    
    @GetMapping("/message/communications")
    public ResponseEntity<List<Map<String, Object>>> getLeadCommunications(
            @RequestParam String entityType,
            @RequestParam Long entityId,
            @RequestParam String type) {
        
        logger.info("📱 Getting {} communications for {} ID: {}", type, entityType, entityId);
        
        if ("WHATSAPP".equals(type)) {
            List<Map<String, Object>> messages = whatsAppService.getMessages(entityType, entityId);
            return ResponseEntity.ok(messages);
        }
        
        return ResponseEntity.ok(List.of());
    }
    
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestParam(required = false) String hub_mode,
            @RequestParam(required = false) String hub_verify_token,
            @RequestParam(required = false) String hub_challenge) {
        
        // Webhook verification
        if ("subscribe".equals(hub_mode) && hub_verify_token != null) {
            logger.info("🔗 WhatsApp webhook verification request");
            return ResponseEntity.ok(hub_challenge);
        }
        
        // Handle incoming messages
        if (payload.containsKey("entry")) {
            logger.info("📱 Received WhatsApp webhook: {}", payload);
            processWebhookPayload(payload);
        }
        
        return ResponseEntity.ok("OK");
    }
    
    private void processWebhookPayload(Map<String, Object> payload) {
        List<Map<String, Object>> entries = (List<Map<String, Object>>) payload.get("entry");
        
        for (Map<String, Object> entry : entries) {
            String businessAccountId = (String) entry.get("id");
            
            List<Map<String, Object>> changes = (List<Map<String, Object>>) entry.get("changes");
            for (Map<String, Object> change : changes) {
                Map<String, Object> value = (Map<String, Object>) change.get("value");
                
                // Handle message status updates
                if (value.containsKey("statuses")) {
                    List<Map<String, Object>> statuses = (List<Map<String, Object>>) value.get("statuses");
                    for (Map<String, Object> status : statuses) {
                        String messageId = (String) status.get("id");
                        String statusValue = (String) status.get("status");
                        // Update message status in database
                    }
                }
                
                // Handle incoming messages  
                if (value.containsKey("messages")) {
                    List<Map<String, Object>> messages = (List<Map<String, Object>>) value.get("messages");
                    for (Map<String, Object> message : messages) {
                        String messageId = (String) message.get("id");
                        String from = (String) message.get("from");
                        
                        Map<String, Object> text = (Map<String, Object>) message.get("text");
                        String content = text != null ? (String) text.get("body") : "";
                        
                        // Save inbound message to database
                    }
                }
            }
        }
    }
    
    @GetMapping("/webhook")
    public ResponseEntity<String> verifyWebhook(
            @RequestParam String hub_mode,
            @RequestParam String hub_verify_token,
            @RequestParam String hub_challenge) {
        
        logger.info("🔗 WhatsApp webhook verification: mode={}, token={}", hub_mode, hub_verify_token);
        
        if ("subscribe".equals(hub_mode)) {
            return ResponseEntity.ok(hub_challenge);
        }
        
        return ResponseEntity.status(403).body("Forbidden");
    }
}
