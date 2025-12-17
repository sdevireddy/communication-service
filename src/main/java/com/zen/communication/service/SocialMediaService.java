package com.zen.communication.service;

import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.HashMap;

@Service
public class SocialMediaService {

    private final Map<String, SocialPlatformHandler> handlers = new HashMap<>();
    private final WebSocketService webSocketService;

    public SocialMediaService(
            WhatsAppHandler whatsAppHandler,
            FacebookHandler facebookHandler,
            InstagramHandler instagramHandler,
            TwitterHandler twitterHandler,
            LinkedInHandler linkedInHandler,
            TelegramHandler telegramHandler,
            WebSocketService webSocketService) {
        
        this.webSocketService = webSocketService;
        
        handlers.put("whatsapp", whatsAppHandler);
        handlers.put("facebook", facebookHandler);
        handlers.put("instagram", instagramHandler);
        handlers.put("twitter", twitterHandler);
        handlers.put("linkedin", linkedInHandler);
        handlers.put("telegram", telegramHandler);
    }

    public Map<String, Object> sendMessage(String platform, Map<String, Object> request) {
        SocialPlatformHandler handler = handlers.get(platform.toLowerCase());
        if (handler == null) {
            return Map.of("success", false, "error", "Platform not supported: " + platform);
        }
        
        Map<String, Object> result = handler.sendMessage(request);
        
        // Real-time confirmation
        String leadId = (String) request.get("leadId");
        if (leadId != null) {
            webSocketService.notifyLead(leadId, Map.of(
                "type", "message_confirmed",
                "platform", platform,
                "result", result
            ));
        }
        
        return result;
    }

    public void processWebhook(String platform, Map<String, Object> payload) {
        SocialPlatformHandler handler = handlers.get(platform.toLowerCase());
        if (handler != null) {
            handler.processWebhook(payload);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> broadcastCampaign(String campaignId, Map<String, Object> request) {
        Map<String, Object> platforms = (Map<String, Object>) request.get("platforms");
        Map<String, Object> results = new HashMap<>();
        
        for (String platform : platforms.keySet()) {
            Map<String, Object> platformData = (Map<String, Object>) platforms.get(platform);
            platformData.put("campaignId", campaignId);
            
            Map<String, Object> result = sendMessage(platform, platformData);
            results.put(platform, result);
        }
        
        return Map.of("campaignId", campaignId, "results", results);
    }

    public Map<String, Object> sendMediaMessage(String platform, Map<String, Object> request) {
        SocialPlatformHandler handler = handlers.get(platform.toLowerCase());
        if (handler == null) {
            return Map.of("success", false, "error", "Platform not supported: " + platform);
        }
        
        // Call media method if handler supports it
        try {
            if (handler instanceof WhatsAppHandler) {
                return ((WhatsAppHandler) handler).sendMediaMessage(request);
            } else if (handler instanceof FacebookHandler) {
                return ((FacebookHandler) handler).sendMediaMessage(request);
            } else if (handler instanceof InstagramHandler) {
                return ((InstagramHandler) handler).sendMediaMessage(request);
            } else if (handler instanceof TwitterHandler) {
                return ((TwitterHandler) handler).sendMediaMessage(request);
            } else if (handler instanceof TelegramHandler) {
                return ((TelegramHandler) handler).sendMediaMessage(request);
            }
        } catch (Exception e) {
            System.out.println("Media not supported for " + platform + ", sending as text");
        }
        
        return handler.sendMessage(request);
    }
}
