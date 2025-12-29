package com.zen.communication.service;

import com.zen.communication.config.AwsSesProperties;
import com.zen.communication.service.email.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Enhanced email service using interface-based email senders
 * Supports both SMTP (local/dev) and AWS SES (production)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EnhancedEmailService {
    
    private final EmailSender emailSender;
    private final TenantEmailConfigService tenantEmailConfigService;
    
    @Value("${app.email.system.from-email:noreply@ipixelzen.com}")
    private String systemFromEmail;
    
    @Value("${app.email.system.from-name:iPIXELZEN}")
    private String systemFromName;
    
    @Value("${app.email.system.reply-to:support@ipixelzen.com}")
    private String systemReplyTo;
    
    /**
     * Send verification email (transactional)
     */
    public void sendVerificationEmail(String to, String verificationLink, Long tenantId) {
        log.info("Sending verification email to: {} for tenant: {}", to, tenantId);
        
        String subject = "Verify your email address";
        String htmlBody = buildVerificationEmailHtml(verificationLink);
        String textBody = buildVerificationEmailText(verificationLink);
        
        EmailRequest request = EmailRequest.builder()
                .to(to)
                .subject(subject)
                .textBody(textBody)
                .htmlBody(htmlBody)
                .type(EmailType.TRANSACTIONAL)
                .fromEmail(systemFromEmail)
                .fromName(systemFromName)
                .replyTo(systemReplyTo)
                .tenantId(tenantId)
                .build();
        
        // Apply tenant-specific configuration if available
        request = enrichWithTenantConfig(request, tenantId);
        
        emailSender.send(request);
        log.info("Verification email sent successfully to: {}", to);
    }
    
    /**
     * Send password reset email (transactional)
     */
    public void sendPasswordResetEmail(String to, String resetLink, Long tenantId) {
        log.info("Sending password reset email to: {} for tenant: {}", to, tenantId);
        
        String subject = "Reset your password";
        String htmlBody = buildPasswordResetEmailHtml(resetLink);
        String textBody = buildPasswordResetEmailText(resetLink);
        
        EmailRequest request = EmailRequest.builder()
                .to(to)
                .subject(subject)
                .textBody(textBody)
                .htmlBody(htmlBody)
                .type(EmailType.TRANSACTIONAL)
                .fromEmail(systemFromEmail)
                .fromName(systemFromName)
                .replyTo(systemReplyTo)
                .tenantId(tenantId)
                .build();
        
        request = enrichWithTenantConfig(request, tenantId);
        emailSender.send(request);
        log.info("Password reset email sent successfully to: {}", to);
    }
    
    /**
     * Send marketing email (marketing)
     */
    public void sendMarketingEmail(String to, String subject, String htmlBody, String textBody, Long tenantId, Long userId) {
        log.info("Sending marketing email to: {} for tenant: {}", to, tenantId);
        
        EmailRequest request = EmailRequest.builder()
                .to(to)
                .subject(subject)
                .textBody(textBody)
                .htmlBody(htmlBody)
                .type(EmailType.MARKETING)
                .fromEmail(systemFromEmail)
                .fromName(systemFromName)
                .replyTo(systemReplyTo)
                .tenantId(tenantId)
                .userId(userId)
                .build();
        
        request = enrichWithTenantConfig(request, tenantId);
        emailSender.send(request);
        log.info("Marketing email sent successfully to: {}", to);
    }
    
    /**
     * Send email with attachments
     */
    public void sendEmailWithAttachments(String to, String subject, String htmlBody, String textBody, 
                                       List<MultipartFile> files, EmailType type, Long tenantId, Long userId) {
        log.info("Sending email with attachments to: {} for tenant: {}", to, tenantId);
        
        List<EmailAttachment> attachments = new ArrayList<>();
        if (files != null) {
            for (MultipartFile file : files) {
                try {
                    EmailAttachment attachment = EmailAttachment.builder()
                            .filename(file.getOriginalFilename())
                            .contentType(file.getContentType())
                            .content(file.getBytes())
                            .inline(false)
                            .build();
                    attachments.add(attachment);
                } catch (IOException e) {
                    log.error("Failed to process attachment: {}", file.getOriginalFilename(), e);
                    throw new EmailSendException("Failed to process attachment: " + e.getMessage(), e);
                }
            }
        }
        
        EmailRequest request = EmailRequest.builder()
                .to(to)
                .subject(subject)
                .textBody(textBody)
                .htmlBody(htmlBody)
                .type(type)
                .fromEmail(systemFromEmail)
                .fromName(systemFromName)
                .replyTo(systemReplyTo)
                .attachments(attachments)
                .tenantId(tenantId)
                .userId(userId)
                .build();
        
        request = enrichWithTenantConfig(request, tenantId);
        emailSender.send(request);
        log.info("Email with attachments sent successfully to: {}", to);
    }
    
    /**
     * Send bulk emails (marketing)
     */
    public void sendBulkEmails(List<String> recipients, String subject, String htmlBody, String textBody, Long tenantId, Long userId) {
        log.info("Sending bulk emails to {} recipients for tenant: {}", recipients.size(), tenantId);
        
        for (String recipient : recipients) {
            try {
                sendMarketingEmail(recipient, subject, htmlBody, textBody, tenantId, userId);
            } catch (Exception e) {
                log.error("Failed to send bulk email to: {}, error: {}", recipient, e.getMessage());
                // Continue with other recipients
            }
        }
        
        log.info("Bulk email sending completed for tenant: {}", tenantId);
    }
    
    /**
     * Check if email service is available
     */
    public boolean isEmailServiceAvailable() {
        return emailSender.isAvailable();
    }
    
    /**
     * Get current email provider name
     */
    public String getCurrentProvider() {
        return emailSender.getProviderName();
    }
    
    /**
     * Enrich email request with tenant-specific configuration
     */
    private EmailRequest enrichWithTenantConfig(EmailRequest request, Long tenantId) {
        if (tenantId == null) {
            return request;
        }
        
        try {
            // Use the correct method signature from TenantEmailConfigService
            Map<String, Object> tenantConfig = tenantEmailConfigService.getEmailConfig(
                tenantId.toString(), 
                request.getType() == EmailType.MARKETING ? "MARKETING" : "TRANSACTIONAL"
            );
            
            if (tenantConfig == null || tenantConfig.isEmpty()) {
                return request;
            }
            
            return EmailRequest.builder()
                    .to(request.getTo())
                    .cc(request.getCc())
                    .bcc(request.getBcc())
                    .subject(request.getSubject())
                    .textBody(request.getTextBody())
                    .htmlBody(request.getHtmlBody())
                    .type(request.getType())
                    .fromEmail(tenantConfig.get("from_email") != null ? 
                              tenantConfig.get("from_email").toString() : request.getFromEmail())
                    .fromName(tenantConfig.get("from_name") != null ? 
                             tenantConfig.get("from_name").toString() : request.getFromName())
                    .replyTo(tenantConfig.get("reply_to_email") != null ? 
                            tenantConfig.get("reply_to_email").toString() : request.getReplyTo())
                    .priority(request.getPriority())
                    .headers(request.getHeaders())
                    .attachments(request.getAttachments())
                    .tenantId(request.getTenantId())
                    .userId(request.getUserId())
                    .trackingId(request.getTrackingId())
                    .templateName(request.getTemplateName())
                    .templateVariables(request.getTemplateVariables())
                    .build();
        } catch (Exception e) {
            log.warn("Failed to apply tenant email config for tenant: {}, using system defaults", tenantId);
            return request;
        }
    }
    
    private String buildVerificationEmailHtml(String verificationLink) {
        return String.format("""
            <html>
            <body style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
                <div style="background-color: #f8f9fa; padding: 20px; text-align: center;">
                    <h1 style="color: #333;">Verify Your Email Address</h1>
                </div>
                <div style="padding: 20px;">
                    <p>Thank you for signing up! Please click the button below to verify your email address:</p>
                    <div style="text-align: center; margin: 30px 0;">
                        <a href="%s" style="background-color: #007bff; color: white; padding: 12px 24px; text-decoration: none; border-radius: 4px; display: inline-block;">
                            Verify Email Address
                        </a>
                    </div>
                    <p>If the button doesn't work, you can copy and paste this link into your browser:</p>
                    <p style="word-break: break-all; color: #666;">%s</p>
                    <p style="margin-top: 30px; color: #666; font-size: 14px;">
                        If you didn't create an account, you can safely ignore this email.
                    </p>
                </div>
            </body>
            </html>
            """, verificationLink, verificationLink);
    }
    
    private String buildVerificationEmailText(String verificationLink) {
        return String.format("""
            Verify Your Email Address
            
            Thank you for signing up! Please visit the following link to verify your email address:
            
            %s
            
            If you didn't create an account, you can safely ignore this email.
            """, verificationLink);
    }
    
    private String buildPasswordResetEmailHtml(String resetLink) {
        return String.format("""
            <html>
            <body style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
                <div style="background-color: #f8f9fa; padding: 20px; text-align: center;">
                    <h1 style="color: #333;">Reset Your Password</h1>
                </div>
                <div style="padding: 20px;">
                    <p>We received a request to reset your password. Click the button below to create a new password:</p>
                    <div style="text-align: center; margin: 30px 0;">
                        <a href="%s" style="background-color: #dc3545; color: white; padding: 12px 24px; text-decoration: none; border-radius: 4px; display: inline-block;">
                            Reset Password
                        </a>
                    </div>
                    <p>If the button doesn't work, you can copy and paste this link into your browser:</p>
                    <p style="word-break: break-all; color: #666;">%s</p>
                    <p style="margin-top: 30px; color: #666; font-size: 14px;">
                        If you didn't request a password reset, you can safely ignore this email.
                        This link will expire in 24 hours.
                    </p>
                </div>
            </body>
            </html>
            """, resetLink, resetLink);
    }
    
    private String buildPasswordResetEmailText(String resetLink) {
        return String.format("""
            Reset Your Password
            
            We received a request to reset your password. Please visit the following link to create a new password:
            
            %s
            
            If you didn't request a password reset, you can safely ignore this email.
            This link will expire in 24 hours.
            """, resetLink);
    }
}