package com.ninjarpg.controller;

import com.ninjarpg.domain.model.SummonBanner;
import com.ninjarpg.dto.SummonResponse;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.SummonService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/summon")
public class SummonController {
    private final SummonService summon;
    private final AuthContext auth;
    public SummonController(SummonService summon, AuthContext auth) { this.summon = summon; this.auth = auth; }
    @GetMapping("/banners")
    public List<SummonBanner> banners() { return summon.listBanners(); }
    @PostMapping("/{bannerId}")
    public List<SummonResponse> summon(@PathVariable Long bannerId,
                                       @RequestParam(defaultValue = "1") int times,
                                       @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return summon.summon(auth.currentUserId(), bannerId, times, key);
    }
}
