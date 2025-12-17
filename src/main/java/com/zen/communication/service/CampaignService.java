package com.zen.communication.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class CampaignService {

    private final WhatsAppTenantService whatsAppService;
    private final SMSService smsService;
    private final EmailService emailService;

    public CampaignService(WhatsAppTenantService whatsAppService, SMSService smsService, EmailService emailService) {
        this.whatsAppService = whatsAppService;
        this.smsService = smsService;
        this.emailService = emailService;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> sendWhatsAppBroadcast(Map<String, Object> request) {
        List<String> phoneNumbers = (List<String>) request.get("phoneNumbers");
        String message = (String) request.get("message");
        String campaignId = (String) request.get("campaignId");

        int sent = 0;
        for (String phone : phoneNumbers) {
            try {
                whatsAppService.sendMessage(phone, message, "CAMPAIGN", null, null);
                sent++;
            } catch (Exception e) {
                // Log error
            }
        }

        return Map.of(
            "success", true,
            "campaignId", campaignId,
            "totalSent", sent,
            "totalContacts", phoneNumbers.size()
        );
    }

    public Map<String, Object> sendSMSBroadcast(Map<String, Object> request) {
        return Map.of("success", true, "channel", "SMS");
    }

    public Map<String, Object> sendEmailBroadcast(Map<String, Object> request) {
        return Map.of("success", true, "channel", "Email");
    }

    public Map<String, Object> getAnalytics(String campaignId) {
        return Map.of(
            "campaignId", campaignId,
            "sent", 100,
            "delivered", 95,
            "read", 80,
            "replied", 25
        );
    }
    
    public Map<String, Object> getLeadCampaigns(Long leadId) {
        // Mock data - replace with actual database query
        List<Map<String, Object>> campaigns = List.of(
            Map.of(
                "id", 1,
                "name", "Welcome Campaign",
                "type", "email",
                "status", "active",
                "description", "Welcome email sequence for new leads",
                "startDate", "2024-01-01"
            ),
            Map.of(
                "id", 2,
                "name", "Follow-up WhatsApp",
                "type", "whatsapp",
                "status", "active",
                "description", "WhatsApp follow-up campaign",
                "startDate", "2024-01-15"
            )
        );
        
        return Map.of(
            "leadId", leadId,
            "campaigns", campaigns,
            "total", campaigns.size()
        );
    }
}
