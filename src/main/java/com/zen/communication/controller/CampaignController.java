package com.zen.communication.controller;

import org.springframework.web.bind.annotation.*;
import com.zen.communication.service.CampaignService;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/communi/campaigns")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @PostMapping("/whatsapp/broadcast")
    public Map<String, Object> sendWhatsAppBroadcast(@RequestBody Map<String, Object> request) {
        return campaignService.sendWhatsAppBroadcast(request);
    }

    @PostMapping("/sms/broadcast")
    public Map<String, Object> sendSMSBroadcast(@RequestBody Map<String, Object> request) {
        return campaignService.sendSMSBroadcast(request);
    }

    @PostMapping("/email/broadcast")
    public Map<String, Object> sendEmailBroadcast(@RequestBody Map<String, Object> request) {
        return campaignService.sendEmailBroadcast(request);
    }

    @GetMapping("/{campaignId}/analytics")
    public Map<String, Object> getCampaignAnalytics(@PathVariable String campaignId) {
        return campaignService.getAnalytics(campaignId);
    }
    
    @GetMapping("/lead/{leadId}")
    public Map<String, Object> getLeadCampaigns(@PathVariable Long leadId) {
        return campaignService.getLeadCampaigns(leadId);
    }
}
