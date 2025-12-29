package com.zen.communication.service.email;

import com.zen.communication.config.AwsSesProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.*;

import java.nio.charset.StandardCharsets;

/**
 * AWS SES email sender implementation for production environments
 * Uses AWS SES SDK v2 for native SES integration
 */
@Component
@ConditionalOnProperty(name = "app.email.provider", havingValue = "SES")
@RequiredArgsConstructor
@Slf4j
public class SesEmailSender implements EmailSender {
    
    private final SesV2Client sesClient;
    private final AwsSesProperties sesProperties;
    
    @Override
    public void send(EmailRequest request) {
        try {
            log.info("Sending email via AWS SES to: {}, subject: {}, type: {}", 
                    request.getTo(), request.getSubject(), request.getType());
            
            // Determine configuration set based on email type
            String configSet = request.getType() == EmailType.MARKETING
                    ? sesProperties.getConfigurationSet().getMarketing()
                    : sesProperties.getConfigurationSet().getTransactional();
            
            // Build email content
            EmailContent emailContent = buildEmailContent(request);
            
            // Build destination
            Destination destination = buildDestination(request);
            
            // Build send request
            SendEmailRequest.Builder sendRequestBuilder = SendEmailRequest.builder()
                    .destination(destination)
                    .content(emailContent)
                    .fromEmailAddress(formatFromAddress(request))
                    .configurationSetName(configSet);
            
            // Add reply-to if specified
            if (request.getReplyTo() != null && !request.getReplyTo().isEmpty()) {
                sendRequestBuilder.replyToAddresses(request.getReplyTo());
            }
            
            SendEmailRequest sendRequest = sendRequestBuilder.build();
            
            // Send the email
            SendEmailResponse response = sesClient.sendEmail(sendRequest);
            
            log.info("Email sent successfully via AWS SES to: {}, messageId: {}", 
                    request.getTo(), response.messageId());
            
        } catch (Exception e) {
            log.error("Failed to send email via AWS SES to: {}, error: {}", 
                     request.getTo(), e.getMessage(), e);
            throw new EmailSendException(
                "SES email failed: " + e.getMessage(), 
                "SES", 
                request.getTo(), 
                e
            );
        }
    }
    
    @Override
    public boolean isAvailable() {
        try {
            // Test SES connection by getting account sending enabled status
            GetAccountRequest request = GetAccountRequest.builder().build();
            GetAccountResponse response = sesClient.getAccount(request);
            return response.sendingEnabled();
        } catch (Exception e) {
            log.warn("AWS SES email sender not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String getProviderName() {
        return "SES";
    }
    
    private EmailContent buildEmailContent(EmailRequest request) {
        // Build message content
        Message.Builder messageBuilder = Message.builder()
                .subject(Content.builder()
                        .data(request.getSubject())
                        .charset(StandardCharsets.UTF_8.name())
                        .build());
        
        // Build body
        Body.Builder bodyBuilder = Body.builder();
        
        if (request.getTextBody() != null && !request.getTextBody().isEmpty()) {
            bodyBuilder.text(Content.builder()
                    .data(request.getTextBody())
                    .charset(StandardCharsets.UTF_8.name())
                    .build());
        }
        
        if (request.getHtmlBody() != null && !request.getHtmlBody().isEmpty()) {
            bodyBuilder.html(Content.builder()
                    .data(request.getHtmlBody())
                    .charset(StandardCharsets.UTF_8.name())
                    .build());
        }
        
        messageBuilder.body(bodyBuilder.build());
        
        // Handle attachments (if any) - SES v2 requires raw message for attachments
        if (request.getAttachments() != null && !request.getAttachments().isEmpty()) {
            return EmailContent.builder()
                    .raw(RawMessage.builder()
                            .data(SdkBytes.fromByteArray(buildRawMessage(request)))
                            .build())
                    .build();
        } else {
            return EmailContent.builder()
                    .simple(messageBuilder.build())
                    .build();
        }
    }
    
    private Destination buildDestination(EmailRequest request) {
        Destination.Builder destinationBuilder = Destination.builder()
                .toAddresses(request.getTo());
        
        if (request.getCc() != null && !request.getCc().isEmpty()) {
            destinationBuilder.ccAddresses(request.getCc());
        }
        
        if (request.getBcc() != null && !request.getBcc().isEmpty()) {
            destinationBuilder.bccAddresses(request.getBcc());
        }
        
        return destinationBuilder.build();
    }
    
    private String formatFromAddress(EmailRequest request) {
        if (request.getFromName() != null && !request.getFromName().isEmpty()) {
            return String.format("%s <%s>", request.getFromName(), request.getFromEmail());
        } else {
            return request.getFromEmail();
        }
    }
    
    private byte[] buildRawMessage(EmailRequest request) {
        // Build MIME message for attachments
        // This is a simplified implementation - in production, you might want to use
        // a more robust MIME message builder
        StringBuilder message = new StringBuilder();
        
        // Headers
        message.append("From: ").append(formatFromAddress(request)).append("\r\n");
        message.append("To: ").append(request.getTo()).append("\r\n");
        message.append("Subject: ").append(request.getSubject()).append("\r\n");
        message.append("MIME-Version: 1.0\r\n");
        message.append("Content-Type: multipart/mixed; boundary=\"boundary123\"\r\n\r\n");
        
        // Body
        message.append("--boundary123\r\n");
        message.append("Content-Type: text/html; charset=UTF-8\r\n\r\n");
        message.append(request.getHtmlBody() != null ? request.getHtmlBody() : request.getTextBody());
        message.append("\r\n\r\n");
        
        // Attachments (simplified - in production, use proper MIME encoding)
        for (EmailAttachment attachment : request.getAttachments()) {
            message.append("--boundary123\r\n");
            message.append("Content-Type: ").append(attachment.getContentType()).append("\r\n");
            message.append("Content-Disposition: attachment; filename=\"").append(attachment.getFilename()).append("\"\r\n");
            message.append("Content-Transfer-Encoding: base64\r\n\r\n");
            message.append(java.util.Base64.getEncoder().encodeToString(attachment.getContent()));
            message.append("\r\n\r\n");
        }
        
        message.append("--boundary123--\r\n");
        
        return message.toString().getBytes(StandardCharsets.UTF_8);
    }
}