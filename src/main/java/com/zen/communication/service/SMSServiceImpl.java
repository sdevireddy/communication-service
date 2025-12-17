package com.zen.communication.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

@Service
public class SMSServiceImpl {

    private static final Logger logger = LoggerFactory.getLogger(SMSServiceImpl.class);

    @Value("${sms.provider:mock}")
    private String smsProvider;

    @Value("${twilio.account.sid:}")
    private String twilioAccountSid;

    @Value("${twilio.auth.token:}")
    private String twilioAuthToken;

    @Value("${twilio.phone.number:}")
    private String twilioPhoneNumber;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private CommunicationRepository communicationRepository;

    public Map<String, Object> sendSMS(Map<String, Object> request) {
        String phoneNumber = (String) request.get("phoneNumber");
        String message = (String) request.get("message");
        Long userId = request.get("userId") != null ? Long.valueOf(request.get("userId").toString()) : null;
        
        try {
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.SMS);
            communication.setContent(message);
            communication.setToAddress(phoneNumber);
            communication.setStatus(Communication.CommunicationStatus.DRAFT);
            communication.setCreatedBy(userId);
            Communication saved = communicationRepository.save(communication);

            Map<String, Object> result = "twilio".equals(smsProvider) ? 
                sendTwilioSMS(phoneNumber, message) : sendMockSMS(phoneNumber, message);

            saved.setStatus((Boolean) result.get("success") ? Communication.CommunicationStatus.SENT : Communication.CommunicationStatus.FAILED);
            communicationRepository.save(saved);

            result.put("communicationId", saved.getId());
            return result;

        } catch (Exception e) {
            logger.error("Failed to send SMS to {}: {}", phoneNumber, e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    private Map<String, Object> sendTwilioSMS(String to, String message) {
        if (twilioAccountSid.isEmpty() || twilioAuthToken.isEmpty()) {
            return sendMockSMS(to, message);
        }

        try {
            String url = "https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.setBasicAuth(twilioAccountSid, twilioAuthToken);

            String body = "From=" + twilioPhoneNumber + "&To=" + to + "&Body=" + message;
            HttpEntity<String> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            Map<String, Object> responseBody = response.getBody();

            if (response.getStatusCode() == HttpStatus.CREATED && responseBody != null) {
                return Map.of(
                    "success", true,
                    "provider", "twilio",
                    "messageId", responseBody.get("sid")
                );
            } else {
                return Map.of("success", false, "error", "Twilio API error");
            }
        } catch (Exception e) {
            logger.error("Twilio SMS failed: {}", e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    private Map<String, Object> sendMockSMS(String to, String message) {
        logger.info("📱 MOCK SMS to {}: {}", to, message);
        return Map.of(
            "success", true,
            "provider", "mock",
            "messageId", "mock-" + System.currentTimeMillis()
        );
    }

    public CompletableFuture<Map<String, Object>> sendBulkSMS(List<String> phoneNumbers, String message, Long userId) {
        return CompletableFuture.supplyAsync(() -> {
            int success = 0, failed = 0;
            List<String> errors = new ArrayList<>();

            for (String phone : phoneNumbers) {
                try {
                    Map<String, Object> request = Map.of(
                        "phoneNumber", phone,
                        "message", message,
                        "userId", userId != null ? userId : 0L
                    );
                    Map<String, Object> result = sendSMS(request);
                    if ((Boolean) result.get("success")) {
                        success++;
                    } else {
                        failed++;
                        errors.add(phone + ": " + result.get("error"));
                    }
                } catch (Exception e) {
                    failed++;
                    errors.add(phone + ": " + e.getMessage());
                }
            }

            return Map.of(
                "totalSent", phoneNumbers.size(),
                "successCount", success,
                "failedCount", failed,
                "errors", errors
            );
        });
    }
}
