package com.zen.communication.service.email;

/**
 * Common interface for email sending implementations
 * Supports both SMTP (local/dev) and AWS SES (production)
 */
public interface EmailSender {
    
    /**
     * Send an email using the configured provider
     * @param request Email request containing all necessary information
     * @throws EmailSendException if sending fails
     */
    void send(EmailRequest request);
    
    /**
     * Check if the email provider is available and configured
     * @return true if provider is ready to send emails
     */
    boolean isAvailable();
    
    /**
     * Get the provider name for logging/debugging
     * @return provider name (e.g., "SMTP", "SES")
     */
    String getProviderName();
}