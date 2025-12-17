package com.zen.communication.controller;

import com.zen.communication.service.EmailTrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/communi/message/track")
@CrossOrigin(origins = "*")
public class EmailTrackingController {

    @Autowired
    private EmailTrackingService trackingService;

    // 1x1 transparent pixel for email open tracking
    private static final byte[] TRACKING_PIXEL = {
        (byte) 0x47, (byte) 0x49, (byte) 0x46, (byte) 0x38, (byte) 0x39, (byte) 0x61,
        (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x80, (byte) 0x00,
        (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0xFF, (byte) 0xFF,
        (byte) 0xFF, (byte) 0x21, (byte) 0xF9, (byte) 0x04, (byte) 0x01, (byte) 0x00,
        (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x2C, (byte) 0x00, (byte) 0x00,
        (byte) 0x00, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00,
        (byte) 0x00, (byte) 0x02, (byte) 0x02, (byte) 0x04, (byte) 0x01, (byte) 0x00,
        (byte) 0x3B
    };

    @GetMapping("/open/{communicationId}")
    public ResponseEntity<byte[]> trackEmailOpen(@PathVariable Long communicationId) {
        // Track the email open
        trackingService.trackEmailOpen(communicationId);
        
        // Return 1x1 transparent GIF
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_GIF);
        headers.setCacheControl("no-cache, no-store, must-revalidate");
        headers.setPragma("no-cache");
        headers.setExpires(0);
        
        return new ResponseEntity<>(TRACKING_PIXEL, headers, HttpStatus.OK);
    }

    @GetMapping("/click/{communicationId}")
    public ResponseEntity<Void> trackLinkClick(
            @PathVariable Long communicationId,
            @RequestParam String url) {
        
        Map<String, Object> result = trackingService.trackLinkClick(communicationId, url);
        
        if ((Boolean) result.get("tracked")) {
            String redirectUrl = (String) result.get("redirectUrl");
            HttpHeaders headers = new HttpHeaders();
            headers.add("Location", redirectUrl);
            return new ResponseEntity<>(headers, HttpStatus.FOUND);
        } else {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/analytics/{communicationId}")
    public ResponseEntity<Map<String, Object>> getEmailAnalytics(@PathVariable Long communicationId) {
        Map<String, Object> analytics = trackingService.getEmailAnalytics(communicationId);
        return ResponseEntity.ok(analytics);
    }

    @GetMapping("/campaign/{campaignId}/analytics")
    public ResponseEntity<Map<String, Object>> getCampaignAnalytics(@PathVariable String campaignId) {
        Map<String, Object> analytics = trackingService.getCampaignAnalytics(campaignId);
        return ResponseEntity.ok(analytics);
    }
}
