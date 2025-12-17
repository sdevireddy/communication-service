package com.zen.communication.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.HashMap;

@Component
public class InstagramHandlerImpl implements SocialPlatformHandler {

    private static final Logger logger = LoggerFactory.getLogger(InstagramHandlerImpl.class);
    private static final String INSTAGRAM_API_URL = "https://graph.facebook.com/v18.0";

    @Value("${instagram.access.token:}")
    private String accessToken;

    @Value("${instagram.account.id:}")
    private String accountId;

    @Value("${instagram.enabled:false}")
    private boolean enabled;

    private final RestTemplate restTemplate;

    public InstagramHandlerImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String message = (String) request.get("message");
        
        if (!enabled || accessToken.isEmpty()) {
            return sendMockMessage(userId, message);
        }

        try {
            String url = INSTAGRAM_API_URL + "/" + accountId + "/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            Map<String, Object> payload = new HashMap<>();
            payload.put("recipient", Map.of("id", userId));
            payload.put("message", Map.of("text", message));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                return Map.of(
                    "success", true,
                    "platform", "instagram",
                    "messageId", responseBody.get("message_id"),
                    "recipient", userId
                );
            } else {
                return Map.of("success", false, "error", "Instagram API error");
            }

        } catch (Exception e) {
            logger.error("Instagram message failed: {}", e.getMessage());
            return sendMockMessage(userId, message);
        }
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        
        if (!enabled || accessToken.isEmpty()) {
            logger.info("📷 MOCK Instagram Media: {} to {}", mediaType, userId);
            return Map.of("success", true, "platform", "instagram", "messageId", System.currentTimeMillis());
        }

        try {
            String url = INSTAGRAM_API_URL + "/" + accountId + "/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            Map<String, Object> attachment = new HashMap<>();
            attachment.put("type", mediaType);
            attachment.put("payload", Map.of("url", mediaUrl));

            Map<String, Object> payload = new HashMap<>();
            payload.put("recipient", Map.of("id", userId));
            payload.put("message", Map.of("attachment", attachment));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                return Map.of(
                    "success", true,
                    "platform", "instagram",
                    "messageId", responseBody.get("message_id"),
                    "mediaType", mediaType
                );
            } else {
                return Map.of("success", false, "error", "Instagram API error");
            }

        } catch (Exception e) {
            logger.error("Instagram media message failed: {}", e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        logger.info("Processing Instagram webhook: {}", payload);
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> entry = ((java.util.List<Map<String, Object>>) payload.get("entry")).get(0);
            @SuppressWarnings("unchecked")
            Map<String, Object> messaging = ((java.util.List<Map<String, Object>>) entry.get("messaging")).get(0);
            
            if (messaging.containsKey("message")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> message = (Map<String, Object>) messaging.get("message");
                String senderId = (String) ((Map<String, Object>) messaging.get("sender")).get("id");
                String text = (String) message.get("text");
                
                logger.info("Instagram message from {}: {}", senderId, text);
            }
        } catch (Exception e) {
            logger.error("Error processing Instagram webhook: {}", e.getMessage());
        }
    }

    @Override
    public String getPlatformName() {
        return "instagram";
    }

    private Map<String, Object> sendMockMessage(String userId, String message) {
        logger.info("📷 MOCK Instagram to {}: {}", userId, message);
        return Map.of("success", true, "platform", "instagram", "messageId", System.currentTimeMillis());
    }
}
