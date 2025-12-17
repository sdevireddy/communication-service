package com.zen.communication.service;

import java.util.Map;

public interface SocialPlatformHandler {
    Map<String, Object> sendMessage(Map<String, Object> request);
    void processWebhook(Map<String, Object> payload);
    String getPlatformName();
}
