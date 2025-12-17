package com.zen.communication.service;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class InstagramHandler implements SocialPlatformHandler {

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String message = (String) request.get("message");
        
        // Instagram API call
        System.out.println("📷 MOCK Instagram to " + userId + ": " + message);
        
        return Map.of("success", true, "platform", "instagram", "messageId", System.currentTimeMillis());
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        
        System.out.println("📷 MOCK Instagram Media: " + mediaType + " to " + userId);
        
        return Map.of("success", true, "platform", "instagram", "messageId", System.currentTimeMillis());
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        System.out.println("Instagram webhook: " + payload);
    }

    @Override
    public String getPlatformName() {
        return "instagram";
    }
}
