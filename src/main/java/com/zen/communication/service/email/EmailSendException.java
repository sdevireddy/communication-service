package com.zen.communication.service.email;

/**
 * Exception thrown when email sending fails
 */
public class EmailSendException extends RuntimeException {
    
    private final String provider;
    private final String emailTo;
    
    public EmailSendException(String message) {
        super(message);
        this.provider = null;
        this.emailTo = null;
    }
    
    public EmailSendException(String message, Throwable cause) {
        super(message, cause);
        this.provider = null;
        this.emailTo = null;
    }
    
    public EmailSendException(String message, String provider, String emailTo) {
        super(message);
        this.provider = provider;
        this.emailTo = emailTo;
    }
    
    public EmailSendException(String message, String provider, String emailTo, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.emailTo = emailTo;
    }
    
    public String getProvider() {
        return provider;
    }
    
    public String getEmailTo() {
        return emailTo;
    }
}