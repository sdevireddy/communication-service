package com.zen.communication.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zen.communication.repository.CommunicationRepository;
import com.zen.communication.repository.WhatsAppConfigRepository;
import com.zen.entities.tenant.Communication;
import com.zen.entities.tenant.TenantWhatsAppConfig;

@Service
@Transactional
public class WhatsAppTenantService {
    
    private static final Logger logger = LoggerFactory.getLogger(WhatsAppTenantService.class);
    private static final String WHATSAPP_API_URL = "https://graph.facebook.com/v18.0";
    private static final int MAX_MESSAGE_LENGTH = 4096;
    private static final int BULK_MESSAGE_BATCH_SIZE = 50;
    
    @Autowired
    private WhatsAppConfigRepository configRepository;
    
    @Autowired
    private CommunicationRepository communicationRepository;
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * Send a simple text message via WhatsApp
     */
    public Map<String, Object> sendMessage(String to, String message, String entityType, Long entityId, Long userId) {
        return sendMessage(to, message, entityType, entityId, userId, null, null);
    }
    
    /**
     * Send a WhatsApp message with advanced options
     */
    public Map<String, Object> sendMessage(String to, String message, String entityType, Long entityId, 
                                         Long userId, String templateName, Map<String, Object> templateParams) {
        logger.info("📱 Sending WhatsApp message to {} (Entity: {}, ID: {})", to, entityType, entityId);
        
        // Validate input
        if (!isValidPhoneNumber(to)) {
            throw new IllegalArgumentException("Invalid phone number format: " + to);
        }
        
        if (message != null && message.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Message exceeds maximum length of " + MAX_MESSAGE_LENGTH + " characters");
        }
        
        TenantWhatsAppConfig config = getActiveConfig();
        
        try {
            Map<String, Object> payload = buildMessagePayload(to, message, templateName, templateParams);
            Map<String, Object> response = sendToWhatsAppAPI(config, payload);
            
            // Save communication record
            Communication communication = createCommunicationRecord(
                to, message, entityType, entityId, userId, config, response, templateName);
            
            communicationRepository.save(communication);
            
            logger.info("✅ WhatsApp message sent successfully to {} with ID: {}", to, communication.getExternalId());
            
            return Map.of(
                "status", "success",
                "message", "WhatsApp message sent successfully",
                "communicationId", communication.getId(),
                "externalId", communication.getExternalId(),
                "sentAt", communication.getSentAt()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to send WhatsApp message to {}: {}", to, e.getMessage());
            
            // Save failed communication record
            Communication failedCommunication = createFailedCommunicationRecord(
                to, message, entityType, entityId, userId, e.getMessage());
            communicationRepository.save(failedCommunication);
            
            throw new RuntimeException("Failed to send WhatsApp message: " + e.getMessage());
        }
    }
    
    /**
     * Send bulk WhatsApp messages
     */
    @Async
    public CompletableFuture<Map<String, Object>> sendBulkMessages(List<Map<String, Object>> messageRequests, Long userId) {
        logger.info("📱 Starting bulk WhatsApp message send for {} recipients", messageRequests.size());
        
        List<Map<String, Object>> results = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;
        
        // Process in batches to avoid overwhelming the API
        for (int i = 0; i < messageRequests.size(); i += BULK_MESSAGE_BATCH_SIZE) {
            int endIndex = Math.min(i + BULK_MESSAGE_BATCH_SIZE, messageRequests.size());
            List<Map<String, Object>> batch = messageRequests.subList(i, endIndex);
            
            for (Map<String, Object> request : batch) {
                try {
                    String to = (String) request.get("to");
                    String message = (String) request.get("message");
                    String entityType = (String) request.get("entityType");
                    Long entityId = Long.valueOf(request.get("entityId").toString());
                    
                    Map<String, Object> result = sendMessage(to, message, entityType, entityId, userId);
                    result.put("recipient", to);
                    results.add(result);
                    successCount++;
                    
                    // Small delay to respect rate limits
                    Thread.sleep(100);
                    
                } catch (Exception e) {
                    logger.error("Failed to send bulk message to {}: {}", request.get("to"), e.getMessage());
                    results.add(Map.of(
                        "recipient", request.get("to"),
                        "status", "failed",
                        "error", e.getMessage()
                    ));
                    failureCount++;
                }
            }
            
            // Longer delay between batches
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        Map<String, Object> summary = Map.of(
            "totalMessages", messageRequests.size(),
            "successCount", successCount,
            "failureCount", failureCount,
            "results", results,
            "completedAt", LocalDateTime.now()
        );
        
        logger.info("✅ Bulk WhatsApp messaging completed: {} success, {} failures", successCount, failureCount);
        return CompletableFuture.completedFuture(summary);
    }
    
    /**
     * Send template message
     */
    public Map<String, Object> sendTemplateMessage(String to, String templateName, 
                                                  Map<String, Object> parameters, String entityType, 
                                                  Long entityId, Long userId) {
        logger.info("📱 Sending WhatsApp template message '{}' to {}", templateName, to);
        
        TenantWhatsAppConfig config = getActiveConfig();
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("messaging_product", "whatsapp");
        payload.put("to", to);
        payload.put("type", "template");
        
        Map<String, Object> template = new HashMap<>();
        template.put("name", templateName);
        template.put("language", Map.of("code", "en"));
        
        if (parameters != null && !parameters.isEmpty()) {
            List<Map<String, Object>> components = buildTemplateComponents(parameters);
            template.put("components", components);
        }
        
        payload.put("template", template);
        
        try {
            Map<String, Object> response = sendToWhatsAppAPI(config, payload);
            
            Communication communication = createCommunicationRecord(
                to, "Template: " + templateName, entityType, entityId, userId, config, response, templateName);
            
            communicationRepository.save(communication);
            
            return Map.of(
                "status", "success",
                "message", "Template message sent successfully",
                "communicationId", communication.getId(),
                "externalId", communication.getExternalId()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to send template message: {}", e.getMessage());
            throw new RuntimeException("Failed to send template message: " + e.getMessage());
        }
    }
    
    /**
     * Get communication history for an entity
     */
    public List<Map<String, Object>> getMessages(String entityType, Long entityId) {
        List<Communication> messages = communicationRepository.findByEntityTypeAndEntityIdAndCommunicationTypeOrderByCreatedAtDesc(
            Communication.EntityType.valueOf(entityType.toUpperCase()), 
            entityId, 
            Communication.CommunicationType.WHATSAPP);
        
        return messages.stream().map(this::mapCommunicationToResponse).collect(Collectors.toList());
    }
    
    /**
     * Get all WhatsApp communications with pagination and filtering
     */
    public Map<String, Object> getMessagesWithFilters(String entityType, Long entityId, 
                                                     String direction, String status, 
                                                     LocalDateTime fromDate, LocalDateTime toDate,
                                                     int page, int size) {
        // This would typically use a custom repository method with Specification or Criteria API
        List<Communication> allMessages = communicationRepository.findByEntityTypeAndEntityIdAndCommunicationTypeOrderByCreatedAtDesc(
            Communication.EntityType.valueOf(entityType.toUpperCase()), 
            entityId, 
            Communication.CommunicationType.WHATSAPP);
        
        // Apply filters
        List<Communication> filteredMessages = allMessages.stream()
            .filter(msg -> direction == null || msg.getDirection().toString().equalsIgnoreCase(direction))
            .filter(msg -> status == null || msg.getStatus().toString().equalsIgnoreCase(status))
            .filter(msg -> fromDate == null || msg.getCreatedAt().isAfter(fromDate))
            .filter(msg -> toDate == null || msg.getCreatedAt().isBefore(toDate))
            .collect(Collectors.toList());
        
        // Apply pagination
        int start = page * size;
        int end = Math.min(start + size, filteredMessages.size());
        List<Communication> paginatedMessages = filteredMessages.subList(start, end);
        
        return Map.of(
            "messages", paginatedMessages.stream().map(this::mapCommunicationToResponse).collect(Collectors.toList()),
            "totalCount", filteredMessages.size(),
            "page", page,
            "size", size,
            "totalPages", (int) Math.ceil((double) filteredMessages.size() / size)
        );
    }
    
    /**
     * Get message delivery status
     */
    public Map<String, Object> getMessageStatus(String externalId) {
        Optional<Communication> communication = communicationRepository.findByExternalId(externalId);
        
        if (communication.isPresent()) {
            Communication msg = communication.get();
            return Map.of(
                "messageId", msg.getExternalId(),
                "status", msg.getStatus().toString(),
                "sentAt", msg.getSentAt(),
                "deliveredAt", msg.getDeliveredAt(),
                "readAt", msg.getReadAt(),
                "content", msg.getContent(),
                "recipient", msg.getToAddress()
            );
        }
        
        throw new RuntimeException("Message not found with ID: " + externalId);
    }
    
    /**
     * Update message status (typically called by webhook)
     */
    public void updateMessageStatus(String externalId, String status, LocalDateTime timestamp) {
        Optional<Communication> communication = communicationRepository.findByExternalId(externalId);
        
        if (communication.isPresent()) {
            Communication msg = communication.get();
            
            switch (status.toLowerCase()) {
                case "delivered":
                    msg.setStatus(Communication.CommunicationStatus.DELIVERED);
                    msg.setDeliveredAt(timestamp);
                    break;
                case "read":
                    msg.setStatus(Communication.CommunicationStatus.READ);
                    msg.setReadAt(timestamp);
                    break;
                case "failed":
                    msg.setStatus(Communication.CommunicationStatus.FAILED);
                    break;
            }
            
            msg.setUpdatedAt(LocalDateTime.now());
            communicationRepository.save(msg);
            
            logger.info("Updated message {} status to {}", externalId, status);
        }
    }
    
    /**
     * Save or update WhatsApp configuration
     */
    public Map<String, Object> saveConfig(String accessToken, String phoneNumberId, 
                                        String businessAccountId, String phoneNumber, 
                                        String displayName, String tenantId) {
        try {
            // Validate configuration by testing API connection
            if (!validateWhatsAppConfig(accessToken, phoneNumberId)) {
                throw new RuntimeException("Invalid WhatsApp configuration - API test failed");
            }
            
            // Deactivate existing configs
            configRepository.findByIsActive(true).ifPresent(existingConfig -> {
                existingConfig.setIsActive(false);
                configRepository.save(existingConfig);
            });
            
            TenantWhatsAppConfig config = new TenantWhatsAppConfig();
            config.setTenantId(tenantId);
            config.setAccessToken(accessToken);
            config.setPhoneNumberId(phoneNumberId);
            config.setBusinessAccountId(businessAccountId);
            config.setPhoneNumber(phoneNumber);
            config.setDisplayName(displayName);
            config.setIsActive(true);
            
            configRepository.save(config);
            logger.info("✅ WhatsApp config saved for tenant: {}", tenantId);
            
            return Map.of(
                "status", "success",
                "message", "WhatsApp Business API configured successfully",
                "configId", config.getId(),
                "phoneNumber", phoneNumber,
                "displayName", displayName
            );
        } catch (Exception e) {
            logger.error("❌ Failed to save WhatsApp config: {}", e.getMessage());
            return Map.of(
                "status", "error",
                "message", "Failed to save configuration: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get current WhatsApp configuration
     */
    public Map<String, Object> getConfig() {
        Optional<TenantWhatsAppConfig> config = configRepository.findByIsActive(true);
        
        if (config.isPresent()) {
            TenantWhatsAppConfig c = config.get();
            return Map.of(
                "configured", true,
                "phoneNumber", c.getPhoneNumber() != null ? c.getPhoneNumber() : "",
                "displayName", c.getDisplayName() != null ? c.getDisplayName() : "",
                "businessAccountId", c.getBusinessAccountId() != null ? c.getBusinessAccountId() : "",
                "configuredAt", c.getCreatedAt(),
                "lastUpdated", c.getUpdatedAt()
            );
        }
        
        return Map.of("configured", false);
    }
    
    /**
     * Test WhatsApp configuration
     */
    public Map<String, Object> testConfig() {
        try {
            TenantWhatsAppConfig config = getActiveConfig();
            
            // Test API connectivity
            String url = WHATSAPP_API_URL + "/" + config.getPhoneNumberId();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(config.getAccessToken());
            
            HttpEntity<String> request = new HttpEntity<>(headers);
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                return Map.of(
                    "status", "success",
                    "message", "WhatsApp configuration is valid",
                    "phoneNumber", config.getPhoneNumber(),
                    "apiResponse", response.getBody()
                );
            } else {
                return Map.of(
                    "status", "error",
                    "message", "WhatsApp API test failed"
                );
            }
        } catch (Exception e) {
            logger.error("WhatsApp config test failed: {}", e.getMessage());
            return Map.of(
                "status", "error",
                "message", "Configuration test failed: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get communication statistics
     */
    public Map<String, Object> getCommunicationStats(LocalDateTime fromDate, LocalDateTime toDate) {
        List<Communication> communications = communicationRepository.findByCommunicationTypeAndCreatedAtBetween(
            Communication.CommunicationType.WHATSAPP, fromDate, toDate);
        
        long totalMessages = communications.size();
        long sentMessages = communications.stream()
            .filter(c -> c.getStatus() == Communication.CommunicationStatus.SENT)
            .count();
        long deliveredMessages = communications.stream()
            .filter(c -> c.getStatus() == Communication.CommunicationStatus.DELIVERED)
            .count();
        long readMessages = communications.stream()
            .filter(c -> c.getStatus() == Communication.CommunicationStatus.READ)
            .count();
        long failedMessages = communications.stream()
            .filter(c -> c.getStatus() == Communication.CommunicationStatus.FAILED)
            .count();
        
        Map<String, Long> entityBreakdown = communications.stream()
            .collect(Collectors.groupingBy(
                c -> c.getEntityType().toString(),
                Collectors.counting()
            ));
        
        return Map.of(
            "totalMessages", totalMessages,
            "sentMessages", sentMessages,
            "deliveredMessages", deliveredMessages,
            "readMessages", readMessages,
            "failedMessages", failedMessages,
            "deliveryRate", totalMessages > 0 ? (double) deliveredMessages / totalMessages * 100 : 0,
            "readRate", deliveredMessages > 0 ? (double) readMessages / deliveredMessages * 100 : 0,
            "entityBreakdown", entityBreakdown,
            "period", Map.of("from", fromDate, "to", toDate)
        );
    }
    
    // Private helper methods
    
    private TenantWhatsAppConfig getActiveConfig() {
        return configRepository.findByIsActive(true)
            .orElseThrow(() -> new RuntimeException("WhatsApp not configured for this tenant"));
    }
    
    private boolean isValidPhoneNumber(String phoneNumber) {
        // Basic validation - should start with + and contain only digits
        return phoneNumber != null && phoneNumber.matches("\\+\\d{10,15}");
    }
    
    private Map<String, Object> buildMessagePayload(String to, String message, String templateName, Map<String, Object> templateParams) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("messaging_product", "whatsapp");
        payload.put("to", to);
        
        if (templateName != null) {
            payload.put("type", "template");
            Map<String, Object> template = new HashMap<>();
            template.put("name", templateName);
            template.put("language", Map.of("code", "en"));
            
            if (templateParams != null && !templateParams.isEmpty()) {
                template.put("components", buildTemplateComponents(templateParams));
            }
            payload.put("template", template);
        } else {
            payload.put("type", "text");
            payload.put("text", Map.of("body", message));
        }
        
        return payload;
    }
    
    private List<Map<String, Object>> buildTemplateComponents(Map<String, Object> parameters) {
        List<Map<String, Object>> components = new ArrayList<>();
        
        if (parameters.containsKey("body")) {
            Map<String, Object> bodyComponent = new HashMap<>();
            bodyComponent.put("type", "body");
            bodyComponent.put("parameters", parameters.get("body"));
            components.add(bodyComponent);
        }
        
        if (parameters.containsKey("header")) {
            Map<String, Object> headerComponent = new HashMap<>();
            headerComponent.put("type", "header");
            headerComponent.put("parameters", parameters.get("header"));
            components.add(headerComponent);
        }
        
        return components;
    }
    
    private Map<String, Object> sendToWhatsAppAPI(TenantWhatsAppConfig config, Map<String, Object> payload) {
        String url = WHATSAPP_API_URL + "/" + config.getPhoneNumberId() + "/messages";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(config.getAccessToken());
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
        
        ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
        
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("WhatsApp API call failed with status: " + response.getStatusCode());
        }
        
        return response.getBody();
    }
    
    private Communication createCommunicationRecord(String to, String message, String entityType, 
                                                   Long entityId, Long userId, TenantWhatsAppConfig config, 
                                                   Map<String, Object> response, String templateName) {
        Communication communication = new Communication();
        communication.setCommunicationType(Communication.CommunicationType.WHATSAPP);
        communication.setDirection(Communication.Direction.OUTBOUND);
        communication.setToAddress(to);
        communication.setFromAddress(config.getPhoneNumber());
        communication.setContent(message);
        communication.setEntityType(Communication.EntityType.valueOf(entityType.toUpperCase()));
        communication.setEntityId(entityId);
        communication.setCreatedBy(userId);
        communication.setStatus(Communication.CommunicationStatus.SENT);
        communication.setPlatform("WhatsApp Business");
        communication.setSentAt(LocalDateTime.now());
        
        if (templateName != null) {
            communication.setSubject("Template: " + templateName);
        }
        
        if (response != null && response.containsKey("messages")) {
            List<Map<String, Object>> messages = (List<Map<String, Object>>) response.get("messages");
            if (!messages.isEmpty()) {
                communication.setExternalId((String) messages.get(0).get("id"));
            }
        }
        
        try {
            communication.setMetadata(objectMapper.writeValueAsString(response));
        } catch (Exception e) {
            logger.warn("Failed to serialize response metadata: {}", e.getMessage());
        }
        
        return communication;
    }
    
    private Communication createFailedCommunicationRecord(String to, String message, String entityType, 
                                                         Long entityId, Long userId, String errorMessage) {
        Communication communication = new Communication();
        communication.setCommunicationType(Communication.CommunicationType.WHATSAPP);
        communication.setDirection(Communication.Direction.OUTBOUND);
        communication.setToAddress(to);
        communication.setContent(message);
        communication.setEntityType(Communication.EntityType.valueOf(entityType.toUpperCase()));
        communication.setEntityId(entityId);
        communication.setCreatedBy(userId);
        communication.setStatus(Communication.CommunicationStatus.FAILED);
        communication.setPlatform("WhatsApp Business");
        communication.setMetadata("{\"error\": \"" + errorMessage + "\"}");
        return communication;
    }
    
    private Map<String, Object> mapCommunicationToResponse(Communication msg) {
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("id", msg.getId());
        messageMap.put("externalId", msg.getExternalId());
        messageMap.put("content", msg.getContent());
        messageMap.put("subject", msg.getSubject());
        messageMap.put("fromAddress", msg.getFromAddress());
        messageMap.put("toAddress", msg.getToAddress());
        messageMap.put("direction", msg.getDirection().toString());
        messageMap.put("status", msg.getStatus().toString());
        messageMap.put("platform", msg.getPlatform());
        messageMap.put("createdAt", msg.getCreatedAt());
        messageMap.put("sentAt", msg.getSentAt());
        messageMap.put("deliveredAt", msg.getDeliveredAt());
        messageMap.put("readAt", msg.getReadAt());
        messageMap.put("createdBy", msg.getCreatedBy());
        messageMap.put("entityType", msg.getEntityType().toString());
        messageMap.put("entityId", msg.getEntityId());
        return messageMap;
    }
    
    private boolean validateWhatsAppConfig(String accessToken, String phoneNumberId) {
        try {
            String url = WHATSAPP_API_URL + "/" + phoneNumberId;
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            
            HttpEntity<String> request = new HttpEntity<>(headers);
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
            
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.error("WhatsApp config validation failed: {}", e.getMessage());
            return false;
        }
    }
}
