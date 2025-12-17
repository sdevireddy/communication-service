package com.zen.communication.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

@Service
public class EmailTrackingService {

    private static final Logger logger = LoggerFactory.getLogger(EmailTrackingService.class);

    @Value("${app.base.url:http://localhost:8085}")
    private String baseUrl;

    @Autowired
    private CommunicationRepository communicationRepository;

    public String addTrackingPixel(String htmlContent, Long communicationId) {
        if (htmlContent == null || communicationId == null) {
            return htmlContent;
        }

        String trackingPixel = String.format(
            "<img src=\"%s/api/message/track/open/%d\" width=\"1\" height=\"1\" style=\"display:none;\" alt=\"\"/>",
            baseUrl, communicationId
        );

        // Insert tracking pixel before closing body tag
        if (htmlContent.contains("</body>")) {
            return htmlContent.replace("</body>", trackingPixel + "</body>");
        } else {
            return htmlContent + trackingPixel;
        }
    }

    public String addLinkTracking(String htmlContent, Long communicationId) {
        if (htmlContent == null || communicationId == null) {
            return htmlContent;
        }

        // Pattern to match href attributes
        Pattern linkPattern = Pattern.compile("href=\"(https?://[^\"]+)\"");
        
        return linkPattern.matcher(htmlContent).replaceAll(matchResult -> {
            String originalUrl = matchResult.group(1);
            String trackedUrl = String.format(
                "href=\"%s/api/message/track/click/%d?url=%s\"",
                baseUrl, communicationId, Base64.getEncoder().encodeToString(originalUrl.getBytes())
            );
            return trackedUrl;
        });
    }

    public Map<String, Object> trackEmailOpen(Long communicationId) {
        try {
            Optional<Communication> commOpt = communicationRepository.findById(communicationId);
            if (commOpt.isPresent()) {
                Communication communication = commOpt.get();
                
                // Only track first open
                if (!Communication.CommunicationStatus.READ.equals(communication.getStatus())) {
                    communication.setStatus(Communication.CommunicationStatus.READ);
                    communicationRepository.save(communication);
                    
                    logger.info("Email {} opened at {}", communicationId, LocalDateTime.now());
                    
                    return Map.of(
                        "tracked", true,
                        "communicationId", communicationId,
                        "openedAt", LocalDateTime.now()
                    );
                }
            }
            
            return Map.of("tracked", false, "reason", "Already opened or not found");
            
        } catch (Exception e) {
            logger.error("Failed to track email open for {}: {}", communicationId, e.getMessage());
            return Map.of("tracked", false, "error", e.getMessage());
        }
    }

    public Map<String, Object> trackLinkClick(Long communicationId, String encodedUrl) {
        try {
            String originalUrl = new String(Base64.getDecoder().decode(encodedUrl));
            
            Optional<Communication> commOpt = communicationRepository.findById(communicationId);
            if (commOpt.isPresent()) {
                Communication communication = commOpt.get();
                
                // Update content to include click tracking
                String currentContent = communication.getContent();
                String clickInfo = String.format(" [CLICKED: %s at %s]", originalUrl, LocalDateTime.now());
                communication.setContent(currentContent + clickInfo);
                communicationRepository.save(communication);
                
                logger.info("Email {} link clicked: {} at {}", communicationId, originalUrl, LocalDateTime.now());
                
                return Map.of(
                    "tracked", true,
                    "communicationId", communicationId,
                    "clickedUrl", originalUrl,
                    "clickedAt", LocalDateTime.now(),
                    "redirectUrl", originalUrl
                );
            }
            
            return Map.of("tracked", false, "reason", "Communication not found");
            
        } catch (Exception e) {
            logger.error("Failed to track link click for {}: {}", communicationId, e.getMessage());
            return Map.of("tracked", false, "error", e.getMessage());
        }
    }

    public Map<String, Object> getEmailAnalytics(Long communicationId) {
        try {
            Optional<Communication> commOpt = communicationRepository.findById(communicationId);
            if (commOpt.isPresent()) {
                Communication communication = commOpt.get();
                
                Map<String, Object> analytics = new HashMap<>();
                analytics.put("communicationId", communicationId);
                analytics.put("type", communication.getCommunicationType());
                analytics.put("status", communication.getStatus());
                analytics.put("sentAt", communication.getSentAt());
                analytics.put("toRecipients", communication.getToAddress());
                
                // Parse click information from content
                String content = communication.getContent();
                List<String> clicks = new ArrayList<>();
                if (content != null && content.contains("[CLICKED:")) {
                    String[] parts = content.split("\\[CLICKED:");
                    for (int i = 1; i < parts.length; i++) {
                        String clickInfo = parts[i].substring(0, parts[i].indexOf("]"));
                        clicks.add(clickInfo.trim());
                    }
                }
                analytics.put("clicks", clicks);
                analytics.put("clickCount", clicks.size());
                analytics.put("opened", "OPENED".equals(communication.getStatus()));
                
                return analytics;
            }
            
            return Map.of("error", "Communication not found");
            
        } catch (Exception e) {
            logger.error("Failed to get email analytics for {}: {}", communicationId, e.getMessage());
            return Map.of("error", e.getMessage());
        }
    }

    public List<Map<String, Object>> getBulkEmailAnalytics(List<Long> communicationIds) {
        List<Map<String, Object>> analytics = new ArrayList<>();
        
        for (Long id : communicationIds) {
            analytics.add(getEmailAnalytics(id));
        }
        
        return analytics;
    }

    public Map<String, Object> getCampaignAnalytics(String campaignId) {
        // This would require a campaign_id field in communications table
        // For now, return mock analytics
        return Map.of(
            "campaignId", campaignId,
            "totalSent", 100,
            "totalOpened", 75,
            "totalClicked", 25,
            "openRate", 0.75,
            "clickRate", 0.25,
            "bounceRate", 0.02
        );
    }
}
