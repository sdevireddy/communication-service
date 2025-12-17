package com.zen.communication.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;

@Service
public class WhatsAppBusinessService {
    
    private static final Logger logger = LoggerFactory.getLogger(WhatsAppBusinessService.class);
    private static final String GRAPH_API_URL = "https://graph.facebook.com/v18.0";
    
    @Autowired
    private RestTemplate restTemplate;
    
    // Get all WABAs for a business
    public Map<String, Object> getBusinessAccounts(String businessId, String accessToken) {
        String url = GRAPH_API_URL + "/" + businessId + "/owned_whatsapp_business_accounts";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            logger.error("Failed to get business accounts: {}", e.getMessage());
            throw new RuntimeException("Failed to get business accounts");
        }
    }
    
    // Get phone numbers for WABA
    public Map<String, Object> getPhoneNumbers(String wabaId, String accessToken) {
        String url = GRAPH_API_URL + "/" + wabaId + "/phone_numbers";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            logger.error("Failed to get phone numbers: {}", e.getMessage());
            throw new RuntimeException("Failed to get phone numbers");
        }
    }
    
    // Create message template
    public Map<String, Object> createTemplate(String wabaId, String accessToken, Map<String, Object> templateData) {
        String url = GRAPH_API_URL + "/" + wabaId + "/message_templates";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(templateData, headers);
        
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            logger.error("Failed to create template: {}", e.getMessage());
            throw new RuntimeException("Failed to create template");
        }
    }
    
    // Get message templates
    public Map<String, Object> getTemplates(String wabaId, String accessToken) {
        String url = GRAPH_API_URL + "/" + wabaId + "/message_templates";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            logger.error("Failed to get templates: {}", e.getMessage());
            throw new RuntimeException("Failed to get templates");
        }
    }
    
    // Register phone number to WABA
    public Map<String, Object> registerPhoneNumber(String wabaId, String accessToken, String phoneNumber) {
        String url = GRAPH_API_URL + "/" + wabaId + "/phone_numbers";
        
        Map<String, Object> payload = Map.of(
            "cc", phoneNumber.substring(1, 3), // country code
            "phone_number", phoneNumber.substring(3), // number without country code
            "migrate_phone_number", true
        );
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
        
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            logger.error("Failed to register phone number: {}", e.getMessage());
            throw new RuntimeException("Failed to register phone number");
        }
    }
}
