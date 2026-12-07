package com.ninjarpg.controller;

import com.ninjarpg.dto.StageDto;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.CampaignService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/campaign")
public class CampaignController {
    private final CampaignService campaign;
    private final AuthContext auth;
    public CampaignController(CampaignService campaign, AuthContext auth) { this.campaign = campaign; this.auth = auth; }
    @GetMapping("/stages")
    public List<StageDto> stages() { return campaign.listStages(auth.currentUserId()); }
}
