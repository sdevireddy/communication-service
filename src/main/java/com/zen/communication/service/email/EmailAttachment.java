package com.zen.communication.service.email;

import lombok.Builder;
import lombok.Data;

/**
 * Email attachment DTO
 */
@Data
@Builder
public class EmailAttachment {
    
    private String filename;
    private String contentType;
    private byte[] content;
    private String contentId; // For inline attachments
    private boolean inline;
}