package com.ms.app.controller;

import com.ms.app.dto.AdminMediaImageDTO;
import com.ms.app.model.User;
import com.ms.app.service.AdminMediaService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/media/images")
public class AdminMediaController {
    private final AdminMediaService adminMediaService;

    public AdminMediaController(AdminMediaService adminMediaService) {
        this.adminMediaService = adminMediaService;
    }

    @GetMapping
    public Page<AdminMediaImageDTO> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "40") int size) {
        return adminMediaService.list(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminMediaImageDTO upload(
            @AuthenticationPrincipal User admin,
            @RequestParam("file") MultipartFile file,
            @RequestParam("filename") String filename) {
        return adminMediaService.upload(file, filename, admin);
    }
}
