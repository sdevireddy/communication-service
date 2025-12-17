package com.zen.communication.service;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class FacebookHandler implements SocialPlatformHandler {

    private final SocialWebSocketHandler webSocketHandler;

    public FacebookHandler(SocialWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String message = (String) request.get("message");
        String leadId = (String) request.get("leadId");
        
        // Facebook Messenger API call
        System.out.println("📘 MOCK Facebook to " + userId + ": " + message);
        
        // Real-time notification
        webSocketHandler.sendToLead(leadId, Map.of(
            "type", "message_sent",
            "platform", "facebook",
            "userId", userId,
            "message", message
        ));
        
        return Map.of("success", true, "platform", "facebook", "messageId", System.currentTimeMillis());
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        
        System.out.println("📘 MOCK Facebook Media: " + mediaType + " to " + userId);
        System.out.println("   URL: " + mediaUrl);
        
        return Map.of("success", true, "platform", "facebook", "messageId", System.currentTimeMillis(), "mediaType", mediaType);
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        System.out.println("Facebook webhook: " + payload);
        
        webSocketHandler.broadcast(Map.of(
            "type", "incoming_message",
            "platform", "facebook",
            "payload", payload
        ));
    }

    @Override
    public String getPlatformName() {
        return "facebook";
    }
}
