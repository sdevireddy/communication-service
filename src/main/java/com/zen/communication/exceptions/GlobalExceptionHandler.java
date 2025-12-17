package com.zen.communication.exceptions;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({ConstraintViolationException.class, DataIntegrityViolationException.class})
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(Exception ex) {
        String message = "Duplicate entry or constraint violation detected.";
        String field = "unknown";
        String exceptionDetails = ex.getMessage() != null ? ex.getMessage() : "No details available";

        // Parse the exception message for specific duplicate entry details
        if (ex.getMessage() != null) {
            String lowerMsg = ex.getMessage().toLowerCase();
            
            if (lowerMsg.contains("duplicate entry")) {
                if (lowerMsg.contains("social_media_account") || lowerMsg.contains("uk_social_account")) {
                    message = "Social media account already exists for this platform.";
                    field = "accountId";
                } else if (lowerMsg.contains("whatsapp_config") || lowerMsg.contains("uk_whatsapp_config")) {
                    message = "WhatsApp configuration already exists for this tenant.";
                    field = "tenantId";
                } else if (lowerMsg.contains("google_ads_account") || lowerMsg.contains("uk_google_ads")) {
                    message = "Google Ads account already exists for this customer ID.";
                    field = "customerId";
                } else {
                    message = "Duplicate entry detected: " + extractDuplicateValue(ex.getMessage());
                }
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("field", field);
        response.put("exception", exceptionDetails);
        response.put("data", null);

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException ex) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", ex.getMessage());
        response.put("data", null);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", "An unexpected error occurred: " + ex.getMessage());
        response.put("data", null);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
    
    private String extractDuplicateValue(String message) {
        // Extract the duplicate value from MySQL error message
        // Format: "Duplicate entry 'value' for key 'key_name'"
        try {
            int startIndex = message.indexOf("Duplicate entry '") + 17;
            int endIndex = message.indexOf("'", startIndex);
            if (startIndex > 16 && endIndex > startIndex) {
                return message.substring(startIndex, endIndex);
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }
        return "unknown value";
    }
}
