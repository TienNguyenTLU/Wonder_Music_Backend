package com.ms.app.controller;

import com.ms.app.model.AdminBanner;
import com.ms.app.service.AdminOperationsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PublicBannerController {
    private final AdminOperationsService adminOperationsService;

    public PublicBannerController(AdminOperationsService adminOperationsService) {
        this.adminOperationsService = adminOperationsService;
    }

    @GetMapping("/api/banners/active")
    public List<AdminBanner> listActiveBanners() {
        return adminOperationsService.listActiveBanners();
    }
}
