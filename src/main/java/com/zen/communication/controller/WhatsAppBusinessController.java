package com.zen.communication.controller;

import com.zen.communication.service.WhatsAppBusinessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@RestController
@RequestMapping("/communi/whatsapp/business")
@CrossOrigin(origins = "*")
public class WhatsAppBusinessController {
    
    @Autowired
    private WhatsAppBusinessService businessService;
    
    @GetMapping("/accounts/{businessId}")
    public ResponseEntity<Map<String, Object>> getBusinessAccounts(
            @PathVariable String businessId,
            @RequestParam String accessToken) {
        Map<String, Object> accounts = businessService.getBusinessAccounts(businessId, accessToken);
        return ResponseEntity.ok(accounts);
    }
    
    @GetMapping("/waba/{wabaId}/phone-numbers")
    public ResponseEntity<Map<String, Object>> getPhoneNumbers(
            @PathVariable String wabaId,
            @RequestParam String accessToken) {
        Map<String, Object> phoneNumbers = businessService.getPhoneNumbers(wabaId, accessToken);
        return ResponseEntity.ok(phoneNumbers);
    }
    
    @PostMapping("/waba/{wabaId}/phone-numbers")
    public ResponseEntity<Map<String, Object>> registerPhoneNumber(
            @PathVariable String wabaId,
            @RequestParam String accessToken,
            @RequestBody Map<String, String> request) {
        String phoneNumber = request.get("phoneNumber");
        Map<String, Object> result = businessService.registerPhoneNumber(wabaId, accessToken, phoneNumber);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/waba/{wabaId}/templates")
    public ResponseEntity<Map<String, Object>> createTemplate(
            @PathVariable String wabaId,
            @RequestParam String accessToken,
            @RequestBody Map<String, Object> templateData) {
        Map<String, Object> result = businessService.createTemplate(wabaId, accessToken, templateData);
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/waba/{wabaId}/templates")
    public ResponseEntity<Map<String, Object>> getTemplates(
            @PathVariable String wabaId,
            @RequestParam String accessToken) {
        Map<String, Object> templates = businessService.getTemplates(wabaId, accessToken);
        return ResponseEntity.ok(templates);
    }
}
