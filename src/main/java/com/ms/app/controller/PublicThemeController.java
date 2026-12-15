package com.ms.app.controller;

import com.ms.app.model.ThemeColor;
import com.ms.app.model.ThemeProfile;
import com.ms.app.service.AdminOperationsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicThemeController {
    private final AdminOperationsService adminOperationsService;

    public PublicThemeController(AdminOperationsService adminOperationsService) {
        this.adminOperationsService = adminOperationsService;
    }

    @GetMapping("/api/config/theme")
    public Page<ThemeColor> themeColors(
            @PageableDefault(sort = "colorKey") Pageable pageable) {
        return adminOperationsService.listUserThemeColors(pageable);
    }

    @GetMapping("/api/config/theme-profiles")
    public Page<ThemeProfile> themeProfiles(
            @PageableDefault(size = 20) Pageable pageable) {
        return adminOperationsService.listThemeProfiles(pageable);
    }
}
