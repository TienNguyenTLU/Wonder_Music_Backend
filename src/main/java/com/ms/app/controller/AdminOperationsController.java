package com.ms.app.controller;

import com.ms.app.dto.AdminBannerRequestDTO;
import com.ms.app.dto.AdminDashboardDTO;
import com.ms.app.dto.AdminAuditLogDTO;
import com.ms.app.dto.NotificationBroadcastDTO;
import com.ms.app.dto.SiteLanguageDTO;
import com.ms.app.dto.ThemeColorDTO;
import com.ms.app.dto.ThemeProfileDTO;
import com.ms.app.model.AdminBanner;
import com.ms.app.model.SiteLanguage;
import com.ms.app.model.ThemeColor;
import com.ms.app.model.ThemeProfile;
import com.ms.app.model.User;
import com.ms.app.service.AdminOperationsService;
import com.ms.app.service.AdminAuditLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminOperationsController {
    private final AdminOperationsService adminOperationsService;
    private final AdminAuditLogService adminAuditLogService;

    public AdminOperationsController(AdminOperationsService adminOperationsService,
                                     AdminAuditLogService adminAuditLogService) {
        this.adminOperationsService = adminOperationsService;
        this.adminAuditLogService = adminAuditLogService;
    }

    @GetMapping("/audit-logs")
    public Page<AdminAuditLogDTO> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminAuditLogService.list(page, size);
    }

    @GetMapping("/dashboard")
    public AdminDashboardDTO dashboard(@RequestParam(defaultValue = "7") int days) {
        return adminOperationsService.getDashboard(days);
    }

    @GetMapping("/banners")
    public Page<AdminBanner> listBanners(
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminOperationsService.listBanners(pageable);
    }

    @PostMapping("/banners")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminBanner createBanner(@Valid @RequestBody AdminBannerRequestDTO request) {
        return adminOperationsService.createBanner(request);
    }

    @PutMapping("/banners/{id}")
    public AdminBanner updateBanner(@PathVariable Long id, @Valid @RequestBody AdminBannerRequestDTO request) {
        return adminOperationsService.updateBanner(id, request);
    }

    @PatchMapping("/banners/{id}/status")
    public AdminBanner updateBannerStatus(@PathVariable Long id, @RequestParam String status) {
        return adminOperationsService.updateBannerStatus(id, status);
    }

    @DeleteMapping("/banners/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBanner(@PathVariable Long id) {
        adminOperationsService.deleteBanner(id);
    }

    @GetMapping("/languages")
    public Page<SiteLanguage> listLanguages(
            @PageableDefault(sort = "code") Pageable pageable) {
        return adminOperationsService.listLanguages(pageable);
    }

    @PostMapping("/languages")
    @ResponseStatus(HttpStatus.CREATED)
    public SiteLanguage createLanguage(@Valid @RequestBody SiteLanguageDTO request) {
        return adminOperationsService.createLanguage(request);
    }

    @PutMapping("/languages/{code}")
    public SiteLanguage updateLanguage(@PathVariable String code, @Valid @RequestBody SiteLanguageDTO request) {
        return adminOperationsService.updateLanguage(code, request);
    }

    @DeleteMapping("/languages/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLanguage(@PathVariable String code) {
        adminOperationsService.deleteLanguage(code);
    }

    @GetMapping("/theme-colors")
    public Page<ThemeColor> listThemeColors(
            @PageableDefault(sort = "id") Pageable pageable) {
        return adminOperationsService.listThemeColors(pageable);
    }

    @PutMapping("/theme-colors/{colorKey}")
    public ThemeColor updateThemeColor(
            @PathVariable String colorKey,
            @Valid @RequestBody ThemeColorDTO request) {
        return adminOperationsService.updateThemeColor(colorKey, request);
    }

    @PostMapping("/theme-colors")
    @ResponseStatus(HttpStatus.CREATED)
    public ThemeColor createThemeColor(@Valid @RequestBody ThemeColorDTO request) {
        return adminOperationsService.createThemeColor(request);
    }

    @DeleteMapping("/theme-colors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteThemeColor(@PathVariable Long id) {
        adminOperationsService.deleteThemeColor(id);
    }

    @GetMapping("/theme-profiles")
    public Page<ThemeProfile> listThemeProfiles(
            @PageableDefault(size = 20) Pageable pageable) {
        return adminOperationsService.listThemeProfiles(pageable);
    }

    @PostMapping("/theme-profiles")
    @ResponseStatus(HttpStatus.CREATED)
    public ThemeProfile createThemeProfile(@Valid @RequestBody ThemeProfileDTO request) {
        return adminOperationsService.createThemeProfile(request);
    }

    @PutMapping("/theme-profiles/{id}")
    public ThemeProfile updateThemeProfile(
            @PathVariable Long id,
            @Valid @RequestBody ThemeProfileDTO request) {
        return adminOperationsService.updateThemeProfile(id, request);
    }

    @DeleteMapping("/theme-profiles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteThemeProfile(@PathVariable Long id) {
        adminOperationsService.deleteThemeProfile(id);
    }

    @GetMapping("/notifications")
    public Page<NotificationBroadcastDTO> listNotificationCampaigns(
            @PageableDefault(sort = "sentAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminOperationsService.listNotificationCampaigns(pageable);
    }

    @PostMapping("/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationBroadcastDTO sendNotification(
            @AuthenticationPrincipal User admin,
            @Valid @RequestBody NotificationBroadcastDTO request) {
        return adminOperationsService.sendNotification(request, admin);
    }

    @DeleteMapping("/notifications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotificationCampaign(@PathVariable Long id) {
        adminOperationsService.deleteNotificationCampaign(id);
    }
}
