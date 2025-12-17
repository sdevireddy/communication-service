package com.zen.communication.service;

import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WebSocketService {

    private final Map<String, Object> activeSessions = new ConcurrentHashMap<>();

    private final SocialWebSocketHandler webSocketHandler;

    public WebSocketService(SocialWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    public void notifyLead(String leadId, Map<String, Object> message) {
        webSocketHandler.sendToLead(leadId, message);
    }

    public void broadcast(Map<String, String> payload) {
        webSocketHandler.broadcast(payload);
    }

    public void broadcastIncomingMessage(Map<String, Object> payload) {
        webSocketHandler.broadcast(payload);
    }

    public void addSession(String leadId, Object session) {
        activeSessions.put(leadId, session);
    }

    public void removeSession(String leadId) {
        activeSessions.remove(leadId);
    }
}
