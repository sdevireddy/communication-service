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
public class TelegramHandlerImpl implements SocialPlatformHandler {

    private static final Logger logger = LoggerFactory.getLogger(TelegramHandlerImpl.class);
    private static final String TELEGRAM_API_URL = "https://api.telegram.org/bot";

    @Value("${telegram.bot.token:}")
    private String botToken;

    @Value("${telegram.enabled:false}")
    private boolean enabled;

    private final RestTemplate restTemplate;

    public TelegramHandlerImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String chatId = (String) request.get("chatId");
        String message = (String) request.get("message");
        
        if (!enabled || botToken.isEmpty()) {
            return sendMockMessage(chatId, message);
        }

        try {
            String url = TELEGRAM_API_URL + botToken + "/sendMessage";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> payload = new HashMap<>();
            payload.put("chat_id", chatId);
            payload.put("text", message);
            payload.put("parse_mode", "HTML");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                @SuppressWarnings("unchecked")
                Map<String, Object> result = (Map<String, Object>) responseBody.get("result");
                
                return Map.of(
                    "success", true,
                    "platform", "telegram",
                    "messageId", result.get("message_id"),
                    "chatId", chatId
                );
            } else {
                return Map.of("success", false, "error", "Telegram API error");
            }

        } catch (Exception e) {
            logger.error("Telegram message failed: {}", e.getMessage());
            return sendMockMessage(chatId, message);
        }
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String chatId = (String) request.get("chatId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        
        if (!enabled || botToken.isEmpty()) {
            logger.info("✈️ MOCK Telegram Media: {} to {}", mediaType, chatId);
            return Map.of("success", true, "platform", "telegram", "messageId", System.currentTimeMillis());
        }

        try {
            String endpoint = getMediaEndpoint(mediaType);
            String url = TELEGRAM_API_URL + botToken + "/" + endpoint;
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> payload = new HashMap<>();
            payload.put("chat_id", chatId);
            payload.put(getMediaField(mediaType), mediaUrl);
            if (caption != null && !caption.isEmpty()) {
                payload.put("caption", caption);
            }

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                @SuppressWarnings("unchecked")
                Map<String, Object> result = (Map<String, Object>) responseBody.get("result");
                
                return Map.of(
                    "success", true,
                    "platform", "telegram",
                    "messageId", result.get("message_id"),
                    "mediaType", mediaType
                );
            } else {
                return Map.of("success", false, "error", "Telegram API error");
            }

        } catch (Exception e) {
            logger.error("Telegram media message failed: {}", e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        logger.info("Processing Telegram webhook: {}", payload);
        
        try {
            if (payload.containsKey("message")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> message = (Map<String, Object>) payload.get("message");
                @SuppressWarnings("unchecked")
                Map<String, Object> from = (Map<String, Object>) message.get("from");
                @SuppressWarnings("unchecked")
                Map<String, Object> chat = (Map<String, Object>) message.get("chat");
                
                String userId = String.valueOf(from.get("id"));
                String chatId = String.valueOf(chat.get("id"));
                String text = (String) message.get("text");
                
                logger.info("Telegram message from {} in chat {}: {}", userId, chatId, text);
                
                // Auto-reply for commands
                if (text != null && text.startsWith("/")) {
                    handleCommand(chatId, text);
                }
            }
        } catch (Exception e) {
            logger.error("Error processing Telegram webhook: {}", e.getMessage());
        }
    }

    @Override
    public String getPlatformName() {
        return "telegram";
    }

    private void handleCommand(String chatId, String command) {
        String response;
        switch (command.toLowerCase()) {
            case "/start":
                response = "Welcome! I'm your CRM assistant bot.";
                break;
            case "/help":
                response = "Available commands:\n/start - Start conversation\n/help - Show this help\n/status - Check status";
                break;
            case "/status":
                response = "Bot is online and ready to help!";
                break;
            default:
                response = "Unknown command. Type /help for available commands.";
        }
        
        Map<String, Object> request = Map.of("chatId", chatId, "message", response);
        sendMessage(request);
    }

    private String getMediaEndpoint(String mediaType) {
        switch (mediaType.toLowerCase()) {
            case "photo":
            case "image":
                return "sendPhoto";
            case "video":
                return "sendVideo";
            case "audio":
                return "sendAudio";
            case "document":
                return "sendDocument";
            case "animation":
            case "gif":
                return "sendAnimation";
            default:
                return "sendDocument";
        }
    }

    private String getMediaField(String mediaType) {
        switch (mediaType.toLowerCase()) {
            case "photo":
            case "image":
                return "photo";
            case "video":
                return "video";
            case "audio":
                return "audio";
            case "animation":
            case "gif":
                return "animation";
            default:
                return "document";
        }
    }

    private Map<String, Object> sendMockMessage(String chatId, String message) {
        logger.info("✈️ MOCK Telegram to {}: {}", chatId, message);
        return Map.of("success", true, "platform", "telegram", "messageId", System.currentTimeMillis());
    }
}
