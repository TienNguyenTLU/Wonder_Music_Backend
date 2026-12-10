package com.ms.app.controller;

import com.ms.app.dto.ArtistRequestDTO;
import com.ms.app.dto.ArtistRequestDecisionDTO;
import com.ms.app.dto.ArtistRequestSubmissionDTO;
import com.ms.app.dto.UserAdminDTO;
import com.ms.app.model.User;
import com.ms.app.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminController {
    private final AdminUserService adminUserService;

    public AdminController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/api/admin/users")
    public Page<UserAdminDTO> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String query) {
        return adminUserService.listUsers(page, sort, direction, role, query);
    }

    @GetMapping("/api/admin/users/{id}")
    public UserAdminDTO getUserProfile(@PathVariable Long id) {
        return adminUserService.getUserProfile(id);
    }

    @GetMapping("/api/admin/artist-requests")
    public Page<ArtistRequestDTO> listArtistRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "PENDING") String status) {
        return adminUserService.listArtistRequests(page, status);
    }

    @PostMapping("/api/artist-requests")
    public ResponseEntity<ArtistRequestDTO> submitArtistRequest(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ArtistRequestSubmissionDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUserService.submitArtistRequest(user, request));
    }

    @PostMapping("/api/admin/artist-requests/{id}/approve")
    public ArtistRequestDTO approveArtistRequest(@PathVariable Long id) {
        return adminUserService.approveArtistRequest(id);
    }

    @PostMapping("/api/admin/artist-requests/{id}/decline")
    public ArtistRequestDTO declineArtistRequest(
            @PathVariable Long id,
            @Valid @RequestBody ArtistRequestDecisionDTO decision) {
        return adminUserService.declineArtistRequest(id, decision);
    }
}
