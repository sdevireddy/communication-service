package com.zen.communication.controller;

import com.zen.communication.service.WhatsAppTenantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.Map;

@RestController
@RequestMapping("/communi/whatsapp/manage")
@CrossOrigin(origins = "*")
public class WhatsAppManagementController {
    
    @Autowired
    private WhatsAppTenantService whatsAppService;
    
    @Autowired
    private RestTemplate restTemplate;
    
    @GetMapping("/phone-numbers")
    public ResponseEntity<Map> getPhoneNumbers(@RequestParam String businessAccountId, @RequestParam String accessToken) {
        String url = "https://graph.facebook.com/v18.0/" + businessAccountId + "/phone_numbers";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);
        return response;
    }
    
    @PostMapping("/webhook-subscribe")
    public ResponseEntity<Map> subscribeWebhook(@RequestBody Map<String, String> payload) {
        String phoneNumberId = payload.get("phoneNumberId");
        String accessToken = payload.get("accessToken");
        
        String url = "https://graph.facebook.com/v18.0/" + phoneNumberId + "/subscribed_apps";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        HttpEntity<String> request = new HttpEntity<>(headers);
        
        ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
        return response;
    }
}
