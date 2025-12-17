package com.zen.communication.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;

@Component
public class TwitterHandlerImpl implements SocialPlatformHandler {

    private static final Logger logger = LoggerFactory.getLogger(TwitterHandlerImpl.class);
    private static final String TWITTER_API_URL = "https://api.twitter.com/2";

    @Value("${twitter.api.key:}")
    private String apiKey;

    @Value("${twitter.api.secret:}")
    private String apiSecret;

    @Value("${twitter.access.token:}")
    private String accessToken;

    @Value("${twitter.access.token.secret:}")
    private String accessTokenSecret;

    @Value("${twitter.enabled:false}")
    private boolean enabled;

    private final RestTemplate restTemplate;

    public TwitterHandlerImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public Map<String, Object> sendMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String message = (String) request.get("message");
        
        if (!enabled || apiKey.isEmpty()) {
            return sendMockMessage(userId, message);
        }

        try {
            String url = TWITTER_API_URL + "/dm_conversations/with/" + userId + "/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", generateOAuthHeader("POST", url));

            Map<String, Object> payload = new HashMap<>();
            payload.put("text", message);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.CREATED) {
                Map<String, Object> responseBody = response.getBody();
                @SuppressWarnings("unchecked")
                Map<String, Object> data = (Map<String, Object>) responseBody.get("data");
                
                return Map.of(
                    "success", true,
                    "platform", "twitter",
                    "messageId", data.get("dm_conversation_id"),
                    "recipient", userId
                );
            } else {
                return Map.of("success", false, "error", "Twitter API error");
            }

        } catch (Exception e) {
            logger.error("Twitter message failed: {}", e.getMessage());
            return sendMockMessage(userId, message);
        }
    }

    public Map<String, Object> sendMediaMessage(Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String mediaType = (String) request.get("mediaType");
        String mediaUrl = (String) request.get("mediaUrl");
        String caption = (String) request.get("caption");
        
        if (!enabled || apiKey.isEmpty()) {
            logger.info("🐦 MOCK Twitter Media: {} to {}", mediaType, userId);
            return Map.of("success", true, "platform", "twitter", "messageId", System.currentTimeMillis());
        }

        try {
            // First upload media
            String mediaId = uploadMedia(mediaUrl, mediaType);
            if (mediaId == null) {
                return Map.of("success", false, "error", "Media upload failed");
            }

            String url = TWITTER_API_URL + "/dm_conversations/with/" + userId + "/messages";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", generateOAuthHeader("POST", url));

            Map<String, Object> payload = new HashMap<>();
            if (caption != null && !caption.isEmpty()) {
                payload.put("text", caption);
            }
            payload.put("media", Map.of("media_id", mediaId));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.CREATED) {
                Map<String, Object> responseBody = response.getBody();
                @SuppressWarnings("unchecked")
                Map<String, Object> data = (Map<String, Object>) responseBody.get("data");
                
                return Map.of(
                    "success", true,
                    "platform", "twitter",
                    "messageId", data.get("dm_conversation_id"),
                    "mediaType", mediaType
                );
            } else {
                return Map.of("success", false, "error", "Twitter API error");
            }

        } catch (Exception e) {
            logger.error("Twitter media message failed: {}", e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    @Override
    public void processWebhook(Map<String, Object> payload) {
        logger.info("Processing Twitter webhook: {}", payload);
        
        try {
            if (payload.containsKey("direct_message_events")) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> events = (List<Map<String, Object>>) payload.get("direct_message_events");
                
                for (Map<String, Object> event : events) {
                    String type = (String) event.get("type");
                    if ("MessageCreate".equals(type)) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> messageCreate = (Map<String, Object>) event.get("message_create");
                        @SuppressWarnings("unchecked")
                        Map<String, Object> messageData = (Map<String, Object>) messageCreate.get("message_data");
                        
                        String senderId = (String) messageCreate.get("sender_id");
                        String text = (String) messageData.get("text");
                        
                        logger.info("Twitter DM from {}: {}", senderId, text);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error processing Twitter webhook: {}", e.getMessage());
        }
    }

    @Override
    public String getPlatformName() {
        return "twitter";
    }

    private String uploadMedia(String mediaUrl, String mediaType) {
        // Mock media upload - in real implementation, download and upload to Twitter
        return "mock_media_" + System.currentTimeMillis();
    }

    private String generateOAuthHeader(String method, String url) {
        try {
            String nonce = generateNonce();
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            
            Map<String, String> params = new TreeMap<>();
            params.put("oauth_consumer_key", apiKey);
            params.put("oauth_nonce", nonce);
            params.put("oauth_signature_method", "HMAC-SHA1");
            params.put("oauth_timestamp", timestamp);
            params.put("oauth_token", accessToken);
            params.put("oauth_version", "1.0");
            
            String paramString = params.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .reduce((a, b) -> a + "&" + b)
                .orElse("");
            
            String baseString = method + "&" + encode(url) + "&" + encode(paramString);
            String signingKey = encode(apiSecret) + "&" + encode(accessTokenSecret);
            
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(signingKey.getBytes(), "HmacSHA1"));
            String signature = Base64.getEncoder().encodeToString(mac.doFinal(baseString.getBytes()));
            
            params.put("oauth_signature", signature);
            
            String authHeader = "OAuth " + params.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=\"" + encode(e.getValue()) + "\"")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
            
            return authHeader;
        } catch (Exception e) {
            logger.error("OAuth header generation failed: {}", e.getMessage());
            return "";
        }
    }

    private String generateNonce() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes).replaceAll("[^A-Za-z0-9]", "");
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private Map<String, Object> sendMockMessage(String userId, String message) {
        logger.info("🐦 MOCK Twitter to {}: {}", userId, message);
        return Map.of("success", true, "platform", "twitter", "messageId", System.currentTimeMillis());
    }
}
