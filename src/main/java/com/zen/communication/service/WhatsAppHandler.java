package com.zen.communication.service;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class WhatsAppHandler implements SocialPlatformHandler {

    private final SocialWebSocketHandler webSocketHandler;

    public WhatsAppHandler(SocialWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String phoneNumber = (String) request.get("phoneNumber");
        String message = (String) request.get("message");
        String leadId = (String) request.get("leadId");
        
        // Mock WhatsApp Business API call
        System.out.println("📱 MOCK WhatsApp API: Sending message");
        System.out.println("   To: " + phoneNumber);
        System.out.println("   Message: " + message);
        System.out.println("   Lead ID: " + leadId);
        
        // Real-time status updates
        simulateRealTimeUpdates(leadId, phoneNumber);
        
        return Map.of("success", true, "platform", "whatsapp", "messageId", System.currentTimeMillis());
    }

    private void simulateRealTimeUpdates(String leadId, String phoneNumber) {
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                webSocketHandler.sendToLead(leadId, Map.of(
                    "type", "status_update",
                    "platform", "whatsapp",
                    "status", "delivered",
                    "phoneNumber", phoneNumber
                ));
                
                Thread.sleep(2000);
                webSocketHandler.sendToLead(leadId, Map.of(
                    "type", "status_update",
                    "platform", "whatsapp",
                    "status", "read",
                    "phoneNumber", phoneNumber
                ));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        // Process WhatsApp webhook and broadcast real-time
        System.out.println("WhatsApp webhook: " + payload);
        
        Map<String, Object> realTimeMessage = Map.of(
            "type", "incoming_message",
            "platform", "whatsapp",
            "payload", payload
        );
        
        webSocketHandler.broadcast(realTimeMessage);
    }

    @Override
    public String getPlatformName() {
        return "whatsapp";
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String phoneNumber = (String) request.get("phoneNumber");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        String leadId = (String) request.get("leadId");
        
        System.out.println("📱 MOCK WhatsApp Media: " + mediaType + " to " + phoneNumber);
        System.out.println("   URL: " + mediaUrl);
        System.out.println("   Caption: " + caption);
        
        simulateRealTimeUpdates(leadId, phoneNumber);
        
        return Map.of(
            "success", true, 
            "platform", "whatsapp", 
            "messageId", System.currentTimeMillis(),
            "mediaType", mediaType
        );
    }
}
