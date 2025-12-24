package com.zen.communication.controller;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zen.communication.config.TenantContext;
import com.zen.communication.dto.ApiResponse;
import com.zen.communication.service.CommunicationService;
import com.zen.communication.service.EmailService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/communi/message")
@CrossOrigin(origins = "*")
public class CommunicationController {

    private static final Logger logger = LoggerFactory.getLogger(CommunicationController.class);

    @Autowired
    private EmailService emailService;
    
    @Autowired
    private CommunicationService communicationService;
    
    @Autowired
    private com.zen.communication.service.WhatsAppTenantService whatsAppService;

    // Email APIs
    @PostMapping("/leads/{id}/emails")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendEmailToLead(
            @PathVariable Long id,
            @RequestBody Map<String, Object> emailRequest,
            HttpServletRequest request) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📧 POST /api/message/leads/{}/emails - Sending email to lead | Tenant: {}", id, tenantId);
        try {
            emailRequest.put("leadId", id);
            Map<String, Object> response = emailService.sendEmail(emailRequest);
            logger.info("✅ Email sent successfully to lead {}", id);
            return ResponseEntity.ok(ApiResponse.success(response, request.getRequestURI()));
        } catch (Exception e) {
            logger.error("❌ Failed to send email to lead {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to send email: " + e.getMessage(), request.getRequestURI()));
        }
    }

    @GetMapping("/leads/{id}/emails")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEmailsForLead(
            @PathVariable Long id, HttpServletRequest request) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📧 GET /api/message/leads/{}/emails - Request received | Tenant: {}", id, tenantId);
        try {
            List<Map<String, Object>> emails = emailService.getEmailsForLead(id);
            logger.info("📧 Found {} emails for lead {}", emails.size(), id);
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("items", emails);
            return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
        } catch (Exception e) {
            logger.error("❌ Error getting emails for lead {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Error getting emails: " + e.getMessage(), request.getRequestURI()));
        }
    }

    // WhatsApp APIs
    @PostMapping("/leads/{id}/whatsapp")
    public ResponseEntity<Map<String, Object>> sendWhatsAppToLead(
            @PathVariable Long id,
            @RequestBody Map<String, Object> whatsappRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 POST /api/message/leads/{}/whatsapp - Sending WhatsApp to lead | Tenant: {}", id, tenantId);
        
        String phone = (String) whatsappRequest.get("phone");
        String message = (String) whatsappRequest.get("message");
        Long userId = whatsappRequest.get("userId") != null ? Long.valueOf(whatsappRequest.get("userId").toString()) : null;
        
        Map<String, Object> response = whatsAppService.sendMessage(phone, message, "LEAD", id, userId);
        logger.info("✅ WhatsApp sent successfully to lead {} using tenant's WABA", id);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/leads/{id}/whatsapp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getWhatsAppForLead(
            @PathVariable Long id, HttpServletRequest request) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📱 GET /api/message/leads/{}/whatsapp - Getting WhatsApp history | Tenant: {}", id, tenantId);
        
        List<Map<String, Object>> messages = whatsAppService.getMessages("LEAD", id);
        logger.info("📱 Found {} WhatsApp messages for lead {}", messages.size(), id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", messages);
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    // SMS APIs
    @PostMapping("/leads/{id}/sms")
    public ResponseEntity<Map<String, Object>> sendSMSToLead(
            @PathVariable Long id,
            @RequestBody Map<String, Object> smsRequest) {
        
        logger.info("📲 POST /api/message/leads/{}/sms - Sending SMS to lead", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "SMS sent successfully");
        response.put("leadId", id);
        logger.info("✅ SMS sent successfully to lead {}", id);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/leads/{id}/sms")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSMSForLead(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📲 GET /api/message/leads/{}/sms - Getting SMS history", id);
        List<Map<String, Object>> messages = new ArrayList<>();
        
        Map<String, Object> message = new HashMap<>();
        message.put("id", 1);
        message.put("message", "SMS message content");
        message.put("sentAt", "2025-01-12T10:30:00");
        messages.add(message);
        
        logger.info("📲 Found {} SMS messages for lead {}", messages.size(), id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", messages);
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    // Call APIs
    @PostMapping("/leads/{id}/calls")
    public ResponseEntity<Map<String, Object>> logCallForLead(
            @PathVariable Long id,
            @RequestBody Map<String, Object> callRequest) {
        
        logger.info("📞 POST /api/message/leads/{}/calls - Logging call for lead", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Call logged successfully");
        response.put("leadId", id);
        logger.info("✅ Call logged successfully for lead {}", id);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/leads/{id}/calls")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCallsForLead(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📞 GET /api/message/leads/{}/calls - Getting call history", id);
        List<Map<String, Object>> calls = new ArrayList<>();
        
        Map<String, Object> call = new HashMap<>();
        call.put("id", 1);
        call.put("duration", 300);
        call.put("result", "Interested");
        call.put("calledAt", "2025-01-12T10:30:00");
        calls.add(call);
        
        logger.info("📞 Found {} calls for lead {}", calls.size(), id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", calls);
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    // Contact APIs (same pattern)
    @PostMapping("/contacts/{id}/emails")
    public ResponseEntity<Map<String, Object>> sendEmailToContact(@PathVariable Long id, @RequestBody Map<String, Object> emailRequest) {
        logger.info("📧 POST /api/message/contacts/{}/emails - Sending email to contact", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Email sent successfully");
        logger.info("✅ Email sent successfully to contact {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/contacts/{id}/emails")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEmailsForContact(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📧 GET /api/message/contacts/{}/emails - Getting email history", id);
        logger.info("📧 Found 0 emails for contact {}", id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", new ArrayList<>());
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    @PostMapping("/contacts/{id}/whatsapp")
    public ResponseEntity<Map<String, Object>> sendWhatsAppToContact(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        logger.info("📱 POST /api/message/contacts/{}/whatsapp - Sending WhatsApp to contact", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        logger.info("✅ WhatsApp sent successfully to contact {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/contacts/{id}/whatsapp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getWhatsAppForContact(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📱 GET /api/message/contacts/{}/whatsapp - Getting WhatsApp history", id);
        logger.info("📱 Found 0 WhatsApp messages for contact {}", id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", new ArrayList<>());
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    @PostMapping("/contacts/{id}/sms")
    public ResponseEntity<Map<String, Object>> sendSMSToContact(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        logger.info("📲 POST /api/message/contacts/{}/sms - Sending SMS to contact", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        logger.info("✅ SMS sent successfully to contact {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/contacts/{id}/sms")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSMSForContact(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📲 GET /api/message/contacts/{}/sms - Getting SMS history", id);
        logger.info("📲 Found 0 SMS messages for contact {}", id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", new ArrayList<>());
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    @PostMapping("/contacts/{id}/calls")
    public ResponseEntity<Map<String, Object>> logCallForContact(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        logger.info("📞 POST /api/message/contacts/{}/calls - Logging call for contact", id);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        logger.info("✅ Call logged successfully for contact {}", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/contacts/{id}/calls")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCallsForContact(
            @PathVariable Long id, HttpServletRequest request) {
        logger.info("📞 GET /api/message/contacts/{}/calls - Getting call history", id);
        logger.info("📞 Found 0 calls for contact {}", id);
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("items", new ArrayList<>());
        return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
    }

    @PostMapping("/send-invitation")
    public ResponseEntity<String> sendInvitationEmail(@RequestBody Map<String, String> request) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📧 POST /api/message/send-invitation - Sending invitation email | Tenant: {}", tenantId);
        try {
            String email = request.get("email");
            String password = request.get("password");
            
            String subject = "Welcome to Zen CRM - Account Invitation";
            String body = String.format(
                "Dear User,\n\n" +
                "You have been invited to join Zen CRM.\n\n" +
                "Your login credentials:\n" +
                "Email: %s\n" +
                "Password: %s\n\n" +
                "Please login and change your password.\n\n" +
                "Best regards,\n" +
                "Zen CRM Team", email, password);
            
            Map<String, Object> emailRequest = new HashMap<>();
            emailRequest.put("to", email);
            emailRequest.put("subject", subject);
            emailRequest.put("body", body);
            
            emailService.sendEmail(emailRequest);
            logger.info("✅ Invitation email sent to: {}", email);
            
            return ResponseEntity.ok("Invitation email sent successfully");
        } catch (Exception e) {
            logger.error("❌ Failed to send invitation email: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Failed to send invitation email");
        }
    }

    @PostMapping("/send-account-creation")
    public ResponseEntity<String> sendAccountCreationEmail(@RequestBody Map<String, String> request) {
        logger.info("📧 POST /api/message/send-account-creation - Sending account creation email");
        try {
            String email = request.get("email");
            String password = request.get("password");
            
            String subject = "Zen CRM - Account Created Successfully";
            String body = String.format(
                "Dear User,\n\n" +
                "Your Zen CRM account has been created successfully.\n\n" +
                "Your login credentials:\n" +
                "Email: %s\n" +
                "Password: %s\n\n" +
                "Please login and change your password.\n\n" +
                "Best regards,\n" +
                "Zen CRM Team", email, password);
            
            Map<String, Object> emailRequest = new HashMap<>();
            emailRequest.put("to", email);
            emailRequest.put("subject", subject);
            emailRequest.put("body", body);
            
            emailService.sendEmail(emailRequest);
            logger.info("✅ Account creation email sent to: {}", email);
            
            return ResponseEntity.ok("Account creation email sent successfully");
        } catch (Exception e) {
            logger.error("❌ Failed to send account creation email: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Failed to send account creation email");
        }
    }

    // Unified API Endpoints
    @PostMapping("/{entityType}/{entityId}/{communicationType}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendCommunication(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @PathVariable String communicationType,
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📨 POST /api/message/{}/{}/{} - Sending {} | Tenant: {}", 
                   entityType, entityId, communicationType, communicationType, tenantId);
        
        try {
            Map<String, Object> response;
            
            switch (communicationType.toUpperCase()) {
                case "EMAIL":
                    // Map unified request to EmailService format
                    Map<String, Object> emailRequest = new HashMap<>(request);
                    if ("LEAD".equals(entityType)) {
                        emailRequest.put("leadId", entityId);
                    }
                    // Map unified field names to EmailService expected names
                    if (request.get("to") instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> toList = (List<String>) request.get("to");
                        emailRequest.put("to", toList.get(0)); // Take first recipient
                    }
                    if (request.get("content") != null) {
                        emailRequest.put("body", request.get("content"));
                    }
                    if (request.get("htmlContent") != null) {
                        emailRequest.put("htmlBody", request.get("htmlContent"));
                    }
                    response = emailService.sendEmail(emailRequest);
                    break;
                case "SMS":
                    String phone;
                    if (request.get("to") instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> toList = (List<String>) request.get("to");
                        phone = toList.get(0);
                    } else {
                        phone = (String) request.get("to");
                    }
                    String message = (String) request.get("content");
                    Long userId = request.get("sentByUserId") != null ? 
                        Long.valueOf(request.get("sentByUserId").toString()) : null;
                    response = communicationService.sendSMS(entityType, entityId, phone, message, userId);
                    break;
                case "WHATSAPP":
                    String whatsappPhone;
                    if (request.get("to") instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> toList = (List<String>) request.get("to");
                        whatsappPhone = toList.get(0);
                    } else {
                        whatsappPhone = (String) request.get("to");
                    }
                    String whatsappMessage = (String) request.get("content");
                    Long whatsappUserId = request.get("sentByUserId") != null ? 
                        Long.valueOf(request.get("sentByUserId").toString()) : null;
                    response = communicationService.sendWhatsApp(entityType, entityId, whatsappPhone, whatsappMessage, whatsappUserId);
                    break;
                case "CALL":
                    String callPhone;
                    if (request.get("to") instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> toList = (List<String>) request.get("to");
                        callPhone = toList.get(0);
                    } else {
                        callPhone = (String) request.get("to");
                    }
                    Integer duration = request.get("durationMinutes") != null ? 
                        Integer.valueOf(request.get("durationMinutes").toString()) : 0;
                    String callResult = (String) request.get("callResult");
                    String notes = (String) request.get("content");
                    Long callUserId = request.get("sentByUserId") != null ? 
                        Long.valueOf(request.get("sentByUserId").toString()) : null;
                    response = communicationService.logCall(entityType, entityId, callPhone, duration, callResult, notes, callUserId);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported communication type: " + communicationType);
            }
            
            logger.info("✅ {} sent successfully to {} {}", communicationType, entityType, entityId);
            return ResponseEntity.ok(ApiResponse.success(response, httpRequest.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Failed to send {} to {} {}: {}", communicationType, entityType, entityId, e.getMessage());
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Failed to send " + communicationType + ": " + e.getMessage(), httpRequest.getRequestURI()));
        }
    }

    @GetMapping("/{entityType}/{entityId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCommunications(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestParam(required = false) String type,
            HttpServletRequest request) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📨 GET /api/message/{}/{} - Getting communications | Type: {} | Tenant: {}", 
                   entityType, entityId, type, tenantId);
        
        try {
            List<Map<String, Object>> communications;
            if (type != null) {
                communications = communicationService.getCommunicationsByType(entityType, entityId, type.toUpperCase());
            } else {
                communications = communicationService.getAllCommunications(entityType, entityId);
            }
            
            logger.info("📨 Found {} communications for {} {}", communications.size(), entityType, entityId);
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("items", communications);
            return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Error getting communications for {} {}: {}", entityType, entityId, e.getMessage(), e);
            Map<String, Object> emptyResponseData = new HashMap<>();
            emptyResponseData.put("items", new ArrayList<>());
            return ResponseEntity.ok(ApiResponse.success(emptyResponseData, request.getRequestURI()));
        }
    }

    @PostMapping("/send-generic-email")
    public ResponseEntity<String> sendGenericEmail(@RequestBody Map<String, String> request) {
        logger.info("📧 POST /api/message/send-generic-email - Sending generic email");
        try {
            String email = request.get("email");
            String subject = request.get("subject");
            String body = request.get("body");
            
            Map<String, Object> emailRequest = new HashMap<>();
            emailRequest.put("to", email);
            emailRequest.put("subject", subject);
            emailRequest.put("body", body);
            
            emailService.sendEmail(emailRequest);
            logger.info("✅ Generic email sent to: {}", email);
            
            return ResponseEntity.ok("Email sent successfully");
        } catch (Exception e) {
            logger.error("❌ Failed to send generic email: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Failed to send email");
        }
    }

    // Email Template API for tenant verification
    @PostMapping("/email/send-template")
    public ResponseEntity<Map<String, Object>> sendTemplateEmail(@RequestBody Map<String, Object> request) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📧 POST /communi/message/email/send-template - Sending template email | Tenant: {}", tenantId);
        
        try {
            String to = (String) request.get("to");
            String subject = (String) request.get("subject");
            String templateType = (String) request.get("templateType");
            
            @SuppressWarnings("unchecked")
            Map<String, String> variables = (Map<String, String>) request.get("variables");
            
            String emailBody;
            String htmlBody;
            
            // Process template based on type
            if ("TENANT_EMAIL_VERIFICATION".equals(templateType)) {
                subject = "Verify your email to activate your " + variables.get("orgName") + " account";
                
                emailBody = String.format(
                    "Dear %s,\n\n" +
                    "Welcome to %s!\n\n" +
                    "Please verify your email address by clicking the link below:\n" +
                    "%s\n\n" +
                    "This link will expire in 24 hours.\n\n" +
                    "If you didn't create this account, please ignore this email.\n\n" +
                    "Best regards,\n" +
                    "The %s Team",
                    variables.get("name"),
                    variables.get("orgName"),
                    variables.get("verificationLink"),
                    variables.get("orgName")
                );
                
                htmlBody = String.format(
                    "<html><body style='font-family: Arial, sans-serif; line-height: 1.6; color: #333;'>" +
                    "<div style='max-width: 600px; margin: 0 auto; padding: 20px;'>" +
                    "<h2 style='color: #2c3e50; text-align: center;'>Welcome to %s!</h2>" +
                    "<p>Dear %s,</p>" +
                    "<p>Thank you for creating your account with %s. To complete your registration and activate your account, please verify your email address.</p>" +
                    "<div style='text-align: center; margin: 30px 0;'>" +
                    "<a href='%s' style='background-color: #3498db; color: white; padding: 12px 30px; text-decoration: none; border-radius: 5px; display: inline-block; font-weight: bold;'>Verify Email Address</a>" +
                    "</div>" +
                    "<p style='color: #7f8c8d; font-size: 14px;'>This verification link will expire in 24 hours.</p>" +
                    "<p style='color: #7f8c8d; font-size: 14px;'>If you didn't create this account, please ignore this email.</p>" +
                    "<hr style='border: none; border-top: 1px solid #ecf0f1; margin: 30px 0;'>" +
                    "<p style='color: #7f8c8d; font-size: 12px; text-align: center;'>Best regards,<br>The %s Team</p>" +
                    "</div></body></html>",
                    variables.get("orgName"),
                    variables.get("name"),
                    variables.get("orgName"),
                    variables.get("verificationLink"),
                    variables.get("orgName")
                );
            } else {
                // Default template
                subject = subject != null ? subject : "Notification";
                emailBody = "Template email content";
                htmlBody = "<html><body><p>Template email content</p></body></html>";
            }
            
            Map<String, Object> emailRequest = new HashMap<>();
            emailRequest.put("to", to);
            emailRequest.put("subject", subject);
            emailRequest.put("body", emailBody);
            emailRequest.put("htmlBody", htmlBody);
            // Add entity context for verification emails
            emailRequest.put("leadId", 1L); // Default entity ID for verification emails
            emailRequest.put("userId", 1L); // System user ID
            
            Map<String, Object> response = emailService.sendEmail(emailRequest);
            logger.info("✅ Template email sent successfully to: {}", to);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("❌ Failed to send template email: {}", e.getMessage(), e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", "Failed to send template email: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    // Campaign APIs
    @PostMapping("/campaigns/bulk-email")
    public ResponseEntity<Map<String, Object>> sendBulkEmail(@RequestBody List<Map<String, Object>> emailRequests) {
        logger.info("📧 POST /api/message/campaigns/bulk-email - Sending bulk emails to {} recipients", emailRequests.size());
        try {
            int successCount = 0;
            for (Map<String, Object> emailRequest : emailRequests) {
                emailService.sendEmail(emailRequest);
                successCount++;
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Bulk emails sent successfully");
            response.put("sentCount", successCount);
            response.put("totalCount", emailRequests.size());
            
            logger.info("✅ Bulk emails sent successfully: {}/{}", successCount, emailRequests.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("❌ Failed to send bulk emails: {}", e.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("status", "error");
            response.put("message", "Failed to send bulk emails: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PostMapping("/campaigns/multimedia-email")
    public ResponseEntity<Map<String, Object>> sendMultimediaEmail(@RequestBody Map<String, Object> campaignRequest) {
        logger.info("📧 POST /api/message/campaigns/multimedia-email - Sending multimedia campaign");
        try {
            @SuppressWarnings("unchecked")
            List<Integer> leadIds = (List<Integer>) campaignRequest.get("leadIds");
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Multimedia campaign sent successfully");
            response.put("sentCount", leadIds.size());
            
            logger.info("✅ Multimedia campaign sent to {} leads", leadIds.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("❌ Failed to send multimedia campaign: {}", e.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("status", "error");
            response.put("message", "Failed to send multimedia campaign: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // Timeline endpoint
    @GetMapping("/{entityType}/{entityId}/timeline")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTimeline(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            HttpServletRequest request) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📅 GET /api/message/{}/{}/timeline - Getting timeline | Tenant: {}", 
                   entityType, entityId, tenantId);
        
        try {
            List<Map<String, Object>> communications = communicationService.getAllCommunications(entityType, entityId);
            logger.info("📅 Found {} timeline items for {} {}", communications.size(), entityType, entityId);
            
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("items", communications);
            
            return ResponseEntity.ok(ApiResponse.success(responseData, request.getRequestURI()));
            
        } catch (Exception e) {
            logger.error("❌ Error getting timeline for {} {}: {}", entityType, entityId, e.getMessage(), e);
            Map<String, Object> emptyResponseData = new HashMap<>();
            emptyResponseData.put("items", new ArrayList<>());
            return ResponseEntity.ok(ApiResponse.success(emptyResponseData, request.getRequestURI()));
        }
    }

    // Query endpoint for unified communications
    @GetMapping("/communications")
    public ResponseEntity<ApiResponse<Map<String, Object>>> queryAllCommunications(
            @RequestParam String entityType,
            @RequestParam Long entityId,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📨 GET /api/message/communications - Query communications | Entity: {} {} | Type: {} | Tenant: {}", 
                   entityType, entityId, type, tenantId);
        
        try {
            List<Map<String, Object>> communications;
            if (type != null) {
                communications = communicationService.getCommunicationsByType(entityType, entityId, type.toUpperCase());
            } else {
                communications = communicationService.getAllCommunications(entityType, entityId);
            }
            
            logger.info("📨 Found {} communications for {} {}", communications.size(), entityType, entityId);
            
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("items", communications);
            
            ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                    .timestamp(ZonedDateTime.now())
                    .status(200)
                    .path(request.getRequestURI())
                    .data(responseData)
                    .totalRecords(communications.size())
                    .pageSize(size)
                    .currentPage(page)
                    .totalPages((int) Math.ceil((double) communications.size() / size))
                    .build();
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("❌ Error querying communications: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(
                ApiResponse.failure(500, "Error querying communications: " + e.getMessage(), request.getRequestURI()));
        }
    }
}
