package com.zen.communication.service;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class SocialWebSocketHandler implements WebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String leadId = extractLeadId(session.getUri().getPath());
        sessions.put(leadId, session);
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) {
        // Handle real-time typing indicators
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) {
        String leadId = extractLeadId(session.getUri().getPath());
        sessions.remove(leadId);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        // Handle errors
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    public void sendToLead(String leadId, Object message) {
        WebSocketSession session = sessions.get(leadId);
        if (session != null && session.isOpen()) {
            try {
                String json = objectMapper.writeValueAsString(message);
                session.sendMessage(new TextMessage(json));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void broadcast(Object message) {
        sessions.values().forEach(session -> {
            if (session.isOpen()) {
                try {
                    String json = objectMapper.writeValueAsString(message);
                    session.sendMessage(new TextMessage(json));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private String extractLeadId(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
