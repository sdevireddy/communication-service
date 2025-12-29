package com.zen.communication.service.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;

/**
 * SMTP email sender implementation for local/development environments
 * Uses Spring's JavaMailSender with SMTP configuration
 */
@Component
@ConditionalOnProperty(
    name = "app.email.provider", 
    havingValue = "SMTP", 
    matchIfMissing = true
)
@RequiredArgsConstructor
@Slf4j
public class SmtpEmailSender implements EmailSender {
    
    private final JavaMailSender mailSender;
    
    @Override
    public void send(EmailRequest request) {
        try {
            log.info("Sending email via SMTP to: {}, subject: {}", request.getTo(), request.getSubject());
            
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message, 
                request.getAttachments() != null && !request.getAttachments().isEmpty(), 
                StandardCharsets.UTF_8.name()
            );
            
            // Set recipients
            helper.setTo(request.getTo());
            if (request.getCc() != null && !request.getCc().isEmpty()) {
                helper.setCc(request.getCc().toArray(new String[0]));
            }
            if (request.getBcc() != null && !request.getBcc().isEmpty()) {
                helper.setBcc(request.getBcc().toArray(new String[0]));
            }
            
            // Set sender
            if (request.getFromName() != null && !request.getFromName().isEmpty()) {
                helper.setFrom(request.getFromEmail(), request.getFromName());
            } else {
                helper.setFrom(request.getFromEmail());
            }
            
            // Set reply-to
            if (request.getReplyTo() != null && !request.getReplyTo().isEmpty()) {
                helper.setReplyTo(request.getReplyTo());
            }
            
            // Set subject and content
            helper.setSubject(request.getSubject());
            
            if (request.getHtmlBody() != null && !request.getHtmlBody().isEmpty()) {
                helper.setText(
                    request.getTextBody() != null ? request.getTextBody() : "", 
                    request.getHtmlBody()
                );
            } else {
                helper.setText(request.getTextBody() != null ? request.getTextBody() : "");
            }
            
            // Set priority
            if (request.getPriority() != null) {
                message.setHeader("X-Priority", getPriorityValue(request.getPriority()));
            }
            
            // Add custom headers
            if (request.getHeaders() != null) {
                for (var entry : request.getHeaders().entrySet()) {
                    message.setHeader(entry.getKey(), entry.getValue());
                }
            }
            
            // Add attachments
            if (request.getAttachments() != null) {
                for (EmailAttachment attachment : request.getAttachments()) {
                    ByteArrayResource resource = new ByteArrayResource(attachment.getContent()) {
                        @Override
                        public String getFilename() {
                            return attachment.getFilename();
                        }
                    };
                    
                    if (attachment.isInline()) {
                        helper.addInline(attachment.getContentId(), resource, attachment.getContentType());
                    } else {
                        helper.addAttachment(attachment.getFilename(), resource, attachment.getContentType());
                    }
                }
            }
            
            // Send the email
            mailSender.send(message);
            
            log.info("Email sent successfully via SMTP to: {}", request.getTo());
            
        } catch (Exception e) {
            log.error("Failed to send email via SMTP to: {}, error: {}", request.getTo(), e.getMessage(), e);
            throw new EmailSendException(
                "SMTP email failed: " + e.getMessage(), 
                "SMTP", 
                request.getTo(), 
                e
            );
        }
    }
    
    @Override
    public boolean isAvailable() {
        try {
            // Test connection by creating a message (doesn't send it)
            mailSender.createMimeMessage();
            return true;
        } catch (Exception e) {
            log.warn("SMTP email sender not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String getProviderName() {
        return "SMTP";
    }
    
    private String getPriorityValue(String priority) {
        if (priority == null) return "3";
        
        switch (priority.toUpperCase()) {
            case "HIGH": return "1";
            case "NORMAL": return "3";
            case "LOW": return "5";
            default: return "3";
        }
    }
}