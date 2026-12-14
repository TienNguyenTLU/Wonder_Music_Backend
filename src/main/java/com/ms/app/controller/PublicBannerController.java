package com.ms.app.controller;

import com.ms.app.model.AdminBanner;
import com.ms.app.service.AdminOperationsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicBannerController {
    private final AdminOperationsService adminOperationsService;

    public PublicBannerController(AdminOperationsService adminOperationsService) {
        this.adminOperationsService = adminOperationsService;
    }

    @GetMapping("/api/banners/active")
    public Page<AdminBanner> listActiveBanners(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminOperationsService.listActiveBanners(pageable);
    }
}
