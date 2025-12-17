package com.zen.communication.service;

import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class SMSService {

    public Map<String, Object> sendSMS(Map<String, Object> request) {
        String phoneNumber = (String) request.get("phoneNumber");
        String message = (String) request.get("message");
        
        // SMS API integration
        System.out.println("SMS to " + phoneNumber + ": " + message);
        
        return Map.of("success", true, "channel", "SMS");
    }
}
