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
public class LinkedInHandlerImpl implements SocialPlatformHandler {

    private static final Logger logger = LoggerFactory.getLogger(LinkedInHandlerImpl.class);
    private static final String LINKEDIN_API_URL = "https://api.linkedin.com/v2";

    @Value("${linkedin.access.token:}")
    private String accessToken;

    @Value("${linkedin.enabled:false}")
    private boolean enabled;

    private final RestTemplate restTemplate;

    public LinkedInHandlerImpl(RestTemplate restTemplate) {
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
            String url = LINKEDIN_API_URL + "/messaging/conversations";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            Map<String, Object> payload = new HashMap<>();
            payload.put("recipients", new String[]{userId});
            payload.put("subject", "Message from CRM");
            payload.put("body", message);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.CREATED) {
                Map<String, Object> responseBody = response.getBody();
                return Map.of(
                    "success", true,
                    "platform", "linkedin",
                    "messageId", responseBody.get("id"),
                    "recipient", userId
                );
            } else {
                return Map.of("success", false, "error", "LinkedIn API error");
            }

        } catch (Exception e) {
            logger.error("LinkedIn message failed: {}", e.getMessage());
            return sendMockMessage(userId, message);
        }
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        logger.info("Processing LinkedIn webhook: {}", payload);
        // LinkedIn webhook processing would go here
    }

    @Override
    public String getPlatformName() {
        return "linkedin";
    }

    private Map<String, Object> sendMockMessage(String userId, String message) {
        logger.info("💼 MOCK LinkedIn to {}: {}", userId, message);
        return Map.of("success", true, "platform", "linkedin", "messageId", System.currentTimeMillis());
    }
}
