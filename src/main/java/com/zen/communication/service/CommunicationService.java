package com.zen.communication.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

@Service
public class CommunicationService {

    @Autowired
    private CommunicationRepository communicationRepository;

    // Get all communications for any entity
    public List<Map<String, Object>> getAllCommunications(String entityType, Long entityId) {
        return getCommunications(entityType, entityId);
    }

    public List<Map<String, Object>> getCommunications(String entityType, Long entityId) {
        try {
            String currentTenant = com.zen.communication.config.TenantContext.getCurrentTenant();
            System.out.println("🔍 Getting communications for " + entityType + " " + entityId + " in tenant: " + currentTenant);
            
            List<Communication> communications = communicationRepository.findAll();
            List<Map<String, Object>> results = new ArrayList<>();
            
            for (Communication comm : communications) {
                Map<String, Object> result = new HashMap<>();
                result.put("id", comm.getId());
                result.put("type", comm.getCommunicationType());
                result.put("subject", comm.getSubject());
                result.put("content", comm.getContent());
                result.put("to_recipients", comm.getToAddress());
                result.put("status", comm.getStatus());
                result.put("sent_at", comm.getSentAt());
                result.put("sent_by_user_id", comm.getCreatedBy());
                results.add(result);
            }
            
            System.out.println("✅ Found " + results.size() + " communications");
            return results;
        } catch (Exception e) {
            System.out.println("❌ Error getting communications: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<Map<String, Object>> getCommunicationsByType(String entityType, Long entityId, String commType) {
        try {
            List<Communication> communications = communicationRepository.findAll();
            List<Map<String, Object>> results = new ArrayList<>();
            
            for (Communication comm : communications) {
                if (commType.equals(comm.getCommunicationType().toString())) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("id", comm.getId());
                    result.put("type", comm.getCommunicationType());
                    result.put("subject", comm.getSubject());
                    result.put("content", comm.getContent());
                    result.put("to_recipients", comm.getToAddress());
                    result.put("status", comm.getStatus());
                    result.put("sent_at", comm.getSentAt());
                    result.put("sent_by_user_id", comm.getCreatedBy());
                    results.add(result);
                }
            }
            
            return results;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @Transactional
    public Map<String, Object> sendWhatsApp(String entityType, Long entityId, String phone, String message, Long userId) {
        try {
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.WHATSAPP);
            communication.setContent(message);
            communication.setToAddress(phone);
            communication.setStatus(Communication.CommunicationStatus.SENT);
            communication.setCreatedBy(userId);
            
            Communication saved = communicationRepository.save(communication);
            
            return Map.of("status", "success", "message", "WhatsApp sent successfully", "id", saved.getId());
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to send WhatsApp: " + e.getMessage());
        }
    }

    @Transactional
    public Map<String, Object> sendSMS(String entityType, Long entityId, String phone, String message, Long userId) {
        try {
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.SMS);
            communication.setContent(message);
            communication.setToAddress(phone);
            communication.setStatus(Communication.CommunicationStatus.SENT);
            communication.setCreatedBy(userId);
            
            Communication saved = communicationRepository.save(communication);
            
            return Map.of("status", "success", "message", "SMS sent successfully", "id", saved.getId());
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to send SMS: " + e.getMessage());
        }
    }

    @Transactional
    public Map<String, Object> logCall(String entityType, Long entityId, String phone, int duration, String result, String notes, Long userId) {
        try {
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.CALL);
            communication.setContent(notes);
            communication.setToAddress(phone);
            communication.setStatus(Communication.CommunicationStatus.SENT);
            communication.setCreatedBy(userId);
            
            Communication saved = communicationRepository.save(communication);
            
            return Map.of("status", "success", "message", "Call logged successfully", "id", saved.getId());
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to log call: " + e.getMessage());
        }
    }
}
