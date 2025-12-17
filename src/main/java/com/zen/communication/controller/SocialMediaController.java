package com.zen.communication.controller;

import org.springframework.web.bind.annotation.*;
import com.zen.communication.service.SocialMediaService;
import java.util.Map;

@RestController
@RequestMapping("/communi/social")
public class SocialMediaController {

    private final SocialMediaService socialMediaService;

    public SocialMediaController(SocialMediaService socialMediaService) {
        this.socialMediaService = socialMediaService;
    }

    @PostMapping("/{platform}/send")
    public Map<String, Object> sendMessage(
            @PathVariable String platform,
            @RequestBody Map<String, Object> request) {
        return socialMediaService.sendMessage(platform, request);
    }

    @PostMapping("/{platform}/send-media")
    public Map<String, Object> sendMediaMessage(
            @PathVariable String platform,
            @RequestBody Map<String, Object> request) {
        return socialMediaService.sendMediaMessage(platform, request);
    }

    @PostMapping("/{platform}/webhook")
    public String handleWebhook(
            @PathVariable String platform,
            @RequestBody Map<String, Object> payload) {
        socialMediaService.processWebhook(platform, payload);
        return "OK";
    }

    @PostMapping("/campaign/{campaignId}/broadcast")
    public Map<String, Object> broadcastCampaign(
            @PathVariable String campaignId,
            @RequestBody Map<String, Object> request) {
        return socialMediaService.broadcastCampaign(campaignId, request);
    }
}
