package com.zen.communication.service.email;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * Email request DTO containing all information needed to send an email
 */
@Data
@Builder
public class EmailRequest {
    
    // Recipients
    private String to;
    private List<String> cc;
    private List<String> bcc;
    
    // Content
    private String subject;
    private String textBody;
    private String htmlBody;
    
    // Sender information
    private String fromEmail;
    private String fromName;
    private String replyTo;
    
    // Email type for configuration set selection
    private EmailType type;
    
    // Priority and metadata
    private String priority; // HIGH, NORMAL, LOW
    private Map<String, String> headers;
    private List<EmailAttachment> attachments;
    
    // Tracking and tenant context
    private Long tenantId;
    private Long userId;
    private String trackingId;
    
    // Template variables (if using template)
    private String templateName;
    private Map<String, Object> templateVariables;
}