package com.zen.communication.controller;

import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/communi/webhook")
public class WebhookController {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookController.class);

    @PostMapping("/email/inbound")
    public ResponseEntity<Object> inboundEmail(@RequestBody InboundEmailPayload payload, HttpServletRequest request) {
        logger.info("📧 Inbound email webhook: from={}, to={}, subject={}", 
            payload.getFrom(), payload.getTo(), payload.getSubject());
        
        // TODO: Process inbound email and store in database
        return ResponseEntity.ok("Email webhook processed");
    }

    @PostMapping("/social/inbound")
    public ResponseEntity<Object> inboundSocial(@RequestBody InboundSocialPayload payload, HttpServletRequest request) {
        logger.info("📱 Inbound social webhook: platform={}, from={}, message={}", 
            payload.getPlatform(), payload.getFrom(), payload.getMessage());
        
        // TODO: Process inbound social message
        return ResponseEntity.ok("Social webhook processed");
    }

    public static class InboundEmailPayload {
        private String to;
        private String from;
        private String subject;
        private String body;
        private LocalDateTime receivedAt;
        
        public String getTo(){return to;} public void setTo(String to){this.to=to;}
        public String getFrom(){return from;} public void setFrom(String from){this.from=from;}
        public String getSubject(){return subject;} public void setSubject(String subject){this.subject=subject;}
        public String getBody(){return body;} public void setBody(String body){this.body=body;}
        public LocalDateTime getReceivedAt(){return receivedAt;} public void setReceivedAt(LocalDateTime receivedAt){this.receivedAt=receivedAt;}
    }

    public static class InboundSocialPayload {
        private String platform;
        private String from;
        private String message;
        private LocalDateTime timestamp;
        
        public String getPlatform(){return platform;} public void setPlatform(String p){this.platform=p;}
        public String getFrom(){return from;} public void setFrom(String f){this.from=f;}
        public String getMessage(){return message;} public void setMessage(String m){this.message=m;}
        public LocalDateTime getTimestamp(){return timestamp;} public void setTimestamp(LocalDateTime t){this.timestamp=t;}
    }
}
