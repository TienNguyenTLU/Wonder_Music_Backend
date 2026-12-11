package com.ms.app.controller;

import com.ms.app.model.ThemeColor;
import com.ms.app.service.AdminOperationsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PublicThemeController {
    private final AdminOperationsService adminOperationsService;

    public PublicThemeController(AdminOperationsService adminOperationsService) {
        this.adminOperationsService = adminOperationsService;
    }

    @GetMapping("/api/config/theme")
    public List<ThemeColor> themeColors() {
        return adminOperationsService.listUserThemeColors();
    }
}
