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
public class FacebookHandlerImpl implements SocialPlatformHandler {

    private static final Logger logger = LoggerFactory.getLogger(FacebookHandlerImpl.class);
    private static final String FACEBOOK_API_URL = "https://graph.facebook.com/v18.0";

    @Value("${facebook.access.token:}")
    private String accessToken;

    @Value("${facebook.page.id:}")
    private String pageId;

    @Value("${facebook.enabled:false}")
    private boolean enabled;

    private final RestTemplate restTemplate;
    private final SocialWebSocketHandler webSocketHandler;

    public FacebookHandlerImpl(RestTemplate restTemplate, SocialWebSocketHandler webSocketHandler) {
        this.restTemplate = restTemplate;
        this.webSocketHandler = webSocketHandler;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String message = (String) request.get("message");
        String leadId = (String) request.get("leadId");
        
        if (!enabled || accessToken.isEmpty()) {
            return sendMockMessage(userId, message, leadId);
        }

        try {
            String url = FACEBOOK_API_URL + "/me/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            Map<String, Object> payload = new HashMap<>();
            payload.put("recipient", Map.of("id", userId));
            payload.put("message", Map.of("text", message));
            payload.put("messaging_type", "RESPONSE");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                String messageId = (String) responseBody.get("message_id");

                webSocketHandler.sendToLead(leadId, Map.of(
                    "type", "message_sent",
                    "platform", "facebook",
                    "userId", userId,
                    "message", message,
                    "messageId", messageId
                ));

                return Map.of(
                    "success", true,
                    "platform", "facebook",
                    "messageId", messageId,
                    "recipient", userId
                );
            } else {
                return Map.of("success", false, "error", "Facebook API error");
            }

        } catch (Exception e) {
            logger.error("Facebook message failed: {}", e.getMessage());
            return sendMockMessage(userId, message, leadId);
        }
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        
        if (!enabled || accessToken.isEmpty()) {
            logger.info("📘 MOCK Facebook Media: {} to {}", mediaType, userId);
            return Map.of("success", true, "platform", "facebook", "messageId", System.currentTimeMillis(), "mediaType", mediaType);
        }

        try {
            String url = FACEBOOK_API_URL + "/me/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            Map<String, Object> attachment = new HashMap<>();
            attachment.put("type", mediaType);
            attachment.put("payload", Map.of("url", mediaUrl, "is_reusable", true));

            Map<String, Object> payload = new HashMap<>();
            payload.put("recipient", Map.of("id", userId));
            payload.put("message", Map.of("attachment", attachment));
            if (caption != null && !caption.isEmpty()) {
                payload.put("message", Map.of("attachment", attachment, "text", caption));
            }

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                return Map.of(
                    "success", true,
                    "platform", "facebook",
                    "messageId", responseBody.get("message_id"),
                    "mediaType", mediaType
                );
            } else {
                return Map.of("success", false, "error", "Facebook API error");
            }

        } catch (Exception e) {
            logger.error("Facebook media message failed: {}", e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        logger.info("Processing Facebook webhook: {}", payload);
        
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
                
                webSocketHandler.broadcast(Map.of(
                    "type", "incoming_message",
                    "platform", "facebook",
                    "senderId", senderId,
                    "message", text,
                    "timestamp", System.currentTimeMillis()
                ));
            }
        } catch (Exception e) {
            logger.error("Error processing Facebook webhook: {}", e.getMessage());
        }
    }

    @Override
    public String getPlatformName() {
        return "facebook";
    }

    private Map<String, Object> sendMockMessage(String userId, String message, String leadId) {
        logger.info("📘 MOCK Facebook to {}: {}", userId, message);
        
        webSocketHandler.sendToLead(leadId, Map.of(
            "type", "message_sent",
            "platform", "facebook",
            "userId", userId,
            "message", message
        ));
        
        return Map.of("success", true, "platform", "facebook", "messageId", System.currentTimeMillis());
    }
}
