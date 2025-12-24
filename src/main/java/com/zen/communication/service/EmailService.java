package com.zen.communication.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JavaMailSender mailSender;
    
    @Autowired
    private CommunicationRepository communicationRepository;
    
    @Value("${app.email.from:sendtosankar@gmail.com}")
    private String defaultFromEmail;

    @Transactional
    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public Long sendEmailToLead(Long leadId, String toEmail, String subject, String body, 
                                                   String htmlBody, List<String> ccEmails, List<String> bccEmails, 
                                                   List<MultipartFile> attachments, String priority, String fromEmail, Long triggeredByUserId) {
        
        String currentTenant = com.zen.communication.config.TenantContext.getCurrentTenant();
        System.out.println("🔍 Current tenant: " + currentTenant);
        
        // Check current database and communications table
        try {
            String currentDb = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            System.out.println("🔍 Current database: " + currentDb);
            
            String checkTableSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'communications'";
            Integer tableCount = jdbcTemplate.queryForObject(checkTableSql, Integer.class, currentTenant);
            System.out.println("🔍 Table check result for tenant " + currentTenant + ": " + tableCount);
            
            // Also check in current database
            Integer currentDbTableCount = jdbcTemplate.queryForObject(checkTableSql, Integer.class, currentDb);
            System.out.println("🔍 Table check result for current db " + currentDb + ": " + currentDbTableCount);
            
            // Try direct table access
            try {
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM communications LIMIT 1", Integer.class);
                System.out.println("✅ Direct access to communications table works");
            } catch (Exception directError) {
                System.out.println("❌ Direct access failed: " + directError.getMessage());
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error checking database/table: " + e.getMessage());
        }
        
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setFrom(fromEmail != null ? fromEmail : defaultFromEmail);
            
            if (ccEmails != null && !ccEmails.isEmpty()) {
                helper.setCc(ccEmails.toArray(new String[0]));
            }
            if (bccEmails != null && !bccEmails.isEmpty()) {
                helper.setBcc(bccEmails.toArray(new String[0]));
            }
            
            if (htmlBody != null && !htmlBody.isEmpty()) {
                helper.setText(body, htmlBody);
            } else {
                helper.setText(body);
            }
            
            if (priority != null) {
                mimeMessage.setHeader("X-Priority", getPriorityValue(priority));
            }
            
            if (attachments != null) {
                for (MultipartFile file : attachments) {
                    helper.addAttachment(file.getOriginalFilename(), file);
                }
            }
            
            // Save to database BEFORE sending email
            System.out.println("💾 Saving email to database using JPA...");
            System.out.println("🔍 Tenant context: " + currentTenant);
            
            try {
                // Test if EntityManager can be created
                System.out.println("🔍 Testing JPA connection...");
            } catch (Exception jpaError) {
                System.out.println("❌ JPA connection test failed: " + jpaError.getMessage());
                throw jpaError;
            }
            
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.EMAIL);
            communication.setEntityType(Communication.EntityType.LEAD); // Required field
            communication.setEntityId(leadId != null ? leadId : 1L); // Required field  
            communication.setDirection(Communication.Direction.OUTBOUND); // Required field
            communication.setSubject(subject);
            communication.setContent(body);
            communication.setFromAddress(fromEmail != null ? fromEmail : defaultFromEmail);
            communication.setToAddress(toEmail);
            communication.setStatus(Communication.CommunicationStatus.DRAFT);
            communication.setCreatedBy(triggeredByUserId);
            communication.setPlatform("SYSTEM"); // Set platform
            
            Communication saved = communicationRepository.save(communication);
            System.out.println("✅ Email saved to database with ID: " + saved.getId());
            Long savedId = saved.getId();
            
            // Now send the actual email
            mailSender.send(mimeMessage);
            
            // Update status to SENT
            saved.setStatus(Communication.CommunicationStatus.SENT);
            communicationRepository.save(saved);
            System.out.println("✅ Email sent and status updated to SENT");
            
            return savedId;
        } catch (Exception e) {
            System.out.println("❌ Email sending failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to send email: " + e.getMessage());
        }
    }
    
    public Long sendSimpleEmail(Long leadId, String toEmail, String subject, String body, Long userId) {
        try {
            return sendEmailToLead(leadId, toEmail, subject, body, null, null, null, null, null, null, userId);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send simple email: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> getEmailsForLead(Long leadId) {
        String sql = "SELECT c.*, u.first_name as user_first_name, u.last_name as user_last_name " +
                    "FROM communications c " +
                    "JOIN communication_associations ca ON c.id = ca.communication_id " +
                    "LEFT JOIN zen_users u ON c.sent_by_user_id = u.id " +
                    "WHERE ca.entity_type = 'LEAD' AND ca.entity_id = ? AND c.type = 'EMAIL' " +
                    "ORDER BY c.sent_at DESC";
        return jdbcTemplate.queryForList(sql, leadId);
    }

    public Map<String, Object> sendEmail(Map<String, Object> request) {
        Long leadId = request.get("leadId") != null ? Long.valueOf(request.get("leadId").toString()) : null;
        String toEmail = (String) request.get("to");
        String subject = (String) request.get("subject");
        String body = (String) request.get("body");
        String htmlBody = (String) request.get("htmlBody");
        String priority = (String) request.get("priority");
        String fromEmail = (String) request.get("from");
        
        @SuppressWarnings("unchecked")
        List<String> ccEmails = (List<String>) request.get("cc");
        @SuppressWarnings("unchecked")
        List<String> bccEmails = (List<String>) request.get("bcc");
        @SuppressWarnings("unchecked")
        List<MultipartFile> attachments = (List<MultipartFile>) request.get("attachments");
        
        try {
            Long userId = request.get("userId") != null ? Long.valueOf(request.get("userId").toString()) : null;
            
            // Send email and save to database
            Long emailId = sendEmailToLead(leadId, toEmail, subject, body, htmlBody, ccEmails, bccEmails, attachments, priority, fromEmail, userId);
            
            return Map.of(
                "status", "success",
                "message", "Email sent successfully",
                "emailId", emailId,
                "leadId", leadId != null ? leadId : 0
            );
        } catch (Exception e) {
            return Map.of(
                "status", "error",
                "message", "Failed to send email: " + e.getMessage(),
                "leadId", leadId != null ? leadId : 0
            );
        }
    }
    
    public Map<String, Object> sendBulkEmails(List<Map<String, Object>> emailRequests) {
        int successCount = 0;
        int failureCount = 0;
        List<String> errors = new ArrayList<>();
        
        for (Map<String, Object> request : emailRequests) {
            try {
                sendEmail(request);
                successCount++;
            } catch (Exception e) {
                failureCount++;
                errors.add("Failed to send to " + request.get("to") + ": " + e.getMessage());
            }
        }
        
        return Map.of(
            "totalEmails", emailRequests.size(),
            "successCount", successCount,
            "failureCount", failureCount,
            "errors", errors
        );
    }
    
    @Async
    public CompletableFuture<Map<String, Object>> sendBulkMultimediaEmails(List<Long> leadIds, String subject, 
                                                                           String body, String htmlBody, 
                                                                           List<String> mediaUrls, 
                                                                           List<MultipartFile> attachments,
                                                                           String templateName) {
        int successCount = 0;
        int failureCount = 0;
        List<String> errors = new ArrayList<>();
        
        for (Long leadId : leadIds) {
            try {
                // Get lead email from database
                String leadEmail = getLeadEmail(leadId);
                if (leadEmail == null) {
                    failureCount++;
                    errors.add("Lead " + leadId + ": Email not found");
                    continue;
                }
                
                // Process multimedia content
                String processedHtmlBody = embedMultimediaContent(htmlBody, mediaUrls);
                
                // Send email with multimedia
                Long userId = getCurrentUserId(); // Get from security context
                sendEmailToLead(leadId, leadEmail, subject, body, processedHtmlBody, 
                              null, null, attachments, "normal", null, userId);
                
                successCount++;
            } catch (Exception e) {
                failureCount++;
                errors.add("Lead " + leadId + ": " + e.getMessage());
            }
        }
        
        return CompletableFuture.completedFuture(Map.of(
            "totalLeads", leadIds.size(),
            "successCount", successCount,
            "failureCount", failureCount,
            "errors", errors
        ));
    }
    
    public Map<String, Object> sendMultimediaEmail(Long leadId, String toEmail, String subject, 
                                                   String body, List<String> imageUrls, 
                                                   List<String> videoUrls, List<MultipartFile> attachments) {
        try {
            // Create rich HTML content with embedded media
            StringBuilder htmlContent = new StringBuilder("<html><body>");
            htmlContent.append("<div style='font-family: Arial, sans-serif;'>");
            htmlContent.append(body.replace("\n", "<br>"));
            
            // Embed images
            if (imageUrls != null) {
                for (String imageUrl : imageUrls) {
                    htmlContent.append("<div style='margin: 10px 0;'>");
                    htmlContent.append("<img src='").append(imageUrl).append("' style='max-width: 100%; height: auto;' alt='Image'/>");
                    htmlContent.append("</div>");
                }
            }
            
            // Embed videos
            if (videoUrls != null) {
                for (String videoUrl : videoUrls) {
                    htmlContent.append("<div style='margin: 10px 0;'>");
                    htmlContent.append("<video controls style='max-width: 100%;'>");
                    htmlContent.append("<source src='").append(videoUrl).append("' type='video/mp4'>");
                    htmlContent.append("Your email client does not support video playback.");
                    htmlContent.append("</video>");
                    htmlContent.append("</div>");
                }
            }
            
            htmlContent.append("</div></body></html>");
            
            Long userId = getCurrentUserId(); // Get from security context
            Long emailId = sendEmailToLead(leadId, toEmail, subject, body, 
                                          htmlContent.toString(), null, null, 
                                          attachments, "normal", null, userId);
            
            return Map.of(
                "status", "success",
                "message", "Multimedia email sent successfully",
                "emailId", emailId,
                "leadId", leadId
            );
        } catch (Exception e) {
            return Map.of(
                "status", "error",
                "message", "Failed to send multimedia email: " + e.getMessage(),
                "leadId", leadId
            );
        }
    }
    
    public Map<String, Object> sendTemplateEmail(Long leadId, String toEmail, String templateName, Map<String, Object> variables) {
        String subject = processTemplate(templateName + "_subject", variables);
        String body = processTemplate(templateName + "_body", variables);
        String htmlBody = processTemplate(templateName + "_html", variables);
        
        Map<String, Object> request = Map.of(
            "leadId", leadId,
            "to", toEmail,
            "subject", subject,
            "body", body,
            "htmlBody", htmlBody
        );
        
        return sendEmail(request);
    }
    
    public List<Map<String, Object>> getEmailAnalytics(Long leadId) {
        String sql = "SELECT status, COUNT(*) as count FROM leads_email WHERE lead_id = ? GROUP BY status";
        return jdbcTemplate.queryForList(sql, leadId);
    }
    
    public Map<String, Object> trackEmailOpen(Long emailId) {
        String sql = "UPDATE leads_email SET opened_at = ?, status = 'OPENED' WHERE id = ? AND opened_at IS NULL";
        int updated = jdbcTemplate.update(sql, LocalDateTime.now(), emailId);
        
        return Map.of(
            "emailId", emailId,
            "tracked", updated > 0,
            "openedAt", LocalDateTime.now()
        );
    }
    
    public List<Map<String, Object>> searchEmails(Long leadId, String searchTerm, String status, LocalDateTime fromDate, LocalDateTime toDate) {
        StringBuilder sql = new StringBuilder("SELECT * FROM leads_email WHERE lead_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(leadId);
        
        if (searchTerm != null && !searchTerm.isEmpty()) {
            sql.append(" AND (subject LIKE ? OR body LIKE ?)");
            params.add("%" + searchTerm + "%");
            params.add("%" + searchTerm + "%");
        }
        
        if (status != null && !status.isEmpty()) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        
        if (fromDate != null) {
            sql.append(" AND sent_at >= ?");
            params.add(fromDate);
        }
        
        if (toDate != null) {
            sql.append(" AND sent_at <= ?");
            params.add(toDate);
        }
        
        sql.append(" ORDER BY sent_at DESC");
        
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
    
    private String getPriorityValue(String priority) {
        switch (priority.toLowerCase()) {
            case "high": return "1";
            case "normal": return "3";
            case "low": return "5";
            default: return "3";
        }
    }
    
    private String processTemplate(String templateName, Map<String, Object> variables) {
        String template = getTemplate(templateName);
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            template = template.replace("{{" + entry.getKey() + "}}", entry.getValue().toString());
        }
        return template;
    }
    
    private String getTemplate(String templateName) {
        Map<String, String> templates = Map.of(
            "welcome_subject", "Welcome to {{companyName}}, {{firstName}}!",
            "welcome_body", "Dear {{firstName}}, welcome to our platform!",
            "welcome_html", "<h1>Welcome {{firstName}}!</h1><p>Thank you for joining {{companyName}}.</p>",
            "multimedia_newsletter", "<div style='max-width: 600px; margin: 0 auto; font-family: Arial, sans-serif;'><h2>{{title}}</h2><p>{{content}}</p>{{media_content}}</div>"
        );
        return templates.getOrDefault(templateName, "Template not found");
    }
    
    private String getLeadEmail(Long leadId) {
        try {
            String sql = "SELECT email FROM leads WHERE id = ?";
            return jdbcTemplate.queryForObject(sql, String.class, leadId);
        } catch (Exception e) {
            return null;
        }
    }
    
    private String embedMultimediaContent(String htmlBody, List<String> mediaUrls) {
        if (mediaUrls == null || mediaUrls.isEmpty()) {
            return htmlBody;
        }
        
        StringBuilder mediaContent = new StringBuilder();
        for (String mediaUrl : mediaUrls) {
            if (isImageUrl(mediaUrl)) {
                mediaContent.append("<div style='text-align: center; margin: 15px 0;'>");
                mediaContent.append("<img src='").append(mediaUrl).append("' style='max-width: 100%; height: auto; border-radius: 8px;' alt='Image'/>");
                mediaContent.append("</div>");
            } else if (isVideoUrl(mediaUrl)) {
                mediaContent.append("<div style='text-align: center; margin: 15px 0;'>");
                mediaContent.append("<video controls style='max-width: 100%; border-radius: 8px;'>");
                mediaContent.append("<source src='").append(mediaUrl).append("' type='video/mp4'>");
                mediaContent.append("</video>");
                mediaContent.append("</div>");
            }
        }
        
        return htmlBody.replace("{{media_content}}", mediaContent.toString());
    }
    
    private boolean isImageUrl(String url) {
        return url.toLowerCase().matches(".+\\.(jpg|jpeg|png|gif|bmp|webp)$");
    }
    
    private boolean isVideoUrl(String url) {
        return url.toLowerCase().matches(".+\\.(mp4|avi|mov|wmv|flv|webm)$");
    }
    
    public List<Map<String, Object>> getEmailsByUser(Long userId) {
        String sql = "SELECT le.*, l.first_name, l.last_name, l.email as lead_email FROM leads_email le LEFT JOIN leads l ON le.lead_id = l.id WHERE le.triggered_by_user_id = ? ORDER BY le.sent_at DESC";
        return jdbcTemplate.queryForList(sql, userId);
    }
    
    public Map<String, Object> getUserEmailStats(Long userId) {
        String sql = "SELECT status, COUNT(*) as count FROM leads_email WHERE triggered_by_user_id = ? GROUP BY status";
        List<Map<String, Object>> stats = jdbcTemplate.queryForList(sql, userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("stats", stats);
        
        String totalSql = "SELECT COUNT(*) as total FROM leads_email WHERE triggered_by_user_id = ?";
        Integer total = jdbcTemplate.queryForObject(totalSql, Integer.class, userId);
        result.put("totalEmails", total);
        
        return result;
    }
    
    private Long getCurrentUserId() {
        // TODO: Implement proper authentication context
        return 1L; // Default system user for now
    }
}
