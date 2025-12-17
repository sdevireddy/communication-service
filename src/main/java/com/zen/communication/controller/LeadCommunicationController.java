package com.zen.communication.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.communication.service.EmailService;
import com.zen.communication.service.WhatsAppTenantService;
import com.zen.entities.tenant.Communication;

@RestController
@RequestMapping("/communi/leads")
public class LeadCommunicationController {

    private final WhatsAppTenantService whatsAppService;
    private final EmailService emailService;
    private final CommunicationRepository communicationRepository;

    public LeadCommunicationController(WhatsAppTenantService whatsAppService, 
                                     EmailService emailService,
                                     CommunicationRepository communicationRepository) {
        this.whatsAppService = whatsAppService;
        this.emailService = emailService;
        this.communicationRepository = communicationRepository;
    }

    // WhatsApp endpoints for leads
    @GetMapping("/{leadId}/whatsapp")
    public List<Map<String, Object>> getLeadWhatsAppMessages(@PathVariable Long leadId) {
        List<Communication> communications = communicationRepository.findAll();
        List<Map<String, Object>> whatsappMessages = new ArrayList<>();
        
        for (Communication comm : communications) {
            if (Communication.CommunicationType.WHATSAPP.equals(comm.getCommunicationType())) {
                Map<String, Object> message = new HashMap<>();
                message.put("id", comm.getId());
                message.put("content", comm.getContent());
                message.put("to_recipients", comm.getToAddress());
                message.put("status", comm.getStatus());
                message.put("sent_at", comm.getSentAt());
                whatsappMessages.add(message);
            }
        }
        return whatsappMessages;
    }

    @PostMapping("/{leadId}/whatsapp")
    public Map<String, Object> sendWhatsAppToLead(@PathVariable Long leadId, @RequestBody Map<String, Object> request) {
        request.put("leadId", leadId.toString());
        String phone = (String) request.get("phone");
        String message = (String) request.get("message");
        Long userId = request.get("userId") != null ? Long.valueOf(request.get("userId").toString()) : null;
        return whatsAppService.sendMessage(phone, message, "LEAD", leadId, userId);
    }

    // Email endpoints for leads
    @GetMapping("/{leadId}/emails")
    public List<Map<String, Object>> getLeadEmails(@PathVariable Long leadId) {
        List<Communication> communications = communicationRepository.findAll();
        List<Map<String, Object>> emails = new ArrayList<>();
        
        for (Communication comm : communications) {
            if (Communication.CommunicationType.EMAIL.equals(comm.getCommunicationType())) {
                Map<String, Object> email = new HashMap<>();
                email.put("id", comm.getId());
                email.put("subject", comm.getSubject());
                email.put("content", comm.getContent());
                email.put("to_recipients", comm.getToAddress());
                email.put("status", comm.getStatus());
                email.put("sent_at", comm.getSentAt());
                emails.add(email);
            }
        }
        return emails;
    }

    @PostMapping("/{leadId}/emails")
    public Map<String, Object> sendEmailToLead(@PathVariable Long leadId, @RequestBody Map<String, Object> request) {
        request.put("leadId", leadId.toString());
        return emailService.sendEmail(request);
    }

    // Get all communications for a lead
    @GetMapping("/{leadId}/communications")
    public List<Communication> getLeadCommunications(@PathVariable Long leadId) {
        return communicationRepository.findAll();
    }
}
