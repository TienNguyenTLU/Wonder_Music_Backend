package com.ms.app.controller;

import com.ms.app.dto.SongReportDTO;
import com.ms.app.dto.SongReportResolutionDTO;
import com.ms.app.dto.SongReportSubmissionDTO;
import com.ms.app.dto.SongReviewDTO;
import com.ms.app.dto.SongReviewDecisionDTO;
import com.ms.app.model.User;
import com.ms.app.service.SongModerationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class SongModerationController {
    private final SongModerationService moderationService;

    public SongModerationController(SongModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @PostMapping("/api/songs/{songId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public SongReportDTO reportSong(
            @PathVariable Long songId,
            @AuthenticationPrincipal User reporter,
            @Valid @RequestBody SongReportSubmissionDTO request) {
        return moderationService.reportSong(songId, request, reporter);
    }

    @GetMapping("/api/admin/songs/reviews")
    public Page<SongReviewDTO> listReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "PENDING") String status) {
        return moderationService.listReviews(page, size, status);
    }

    @PostMapping("/api/admin/songs/{songId}/approve")
    public SongReviewDTO approveSong(
            @PathVariable Long songId,
            @AuthenticationPrincipal User admin) {
        return moderationService.approveSong(songId, admin);
    }

    @PostMapping("/api/admin/songs/{songId}/decline")
    public SongReviewDTO declineSong(
            @PathVariable Long songId,
            @AuthenticationPrincipal User admin,
            @Valid @RequestBody SongReviewDecisionDTO request) {
        return moderationService.declineSong(songId, request, admin);
    }

    @GetMapping("/api/admin/reports/songs")
    public Page<SongReportDTO> listSongReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "OPEN") String status) {
        return moderationService.listSongReports(page, size, status);
    }

    @PatchMapping("/api/admin/reports/songs/{reportId}")
    public SongReportDTO resolveSongReport(
            @PathVariable Long reportId,
            @AuthenticationPrincipal User admin,
            @Valid @RequestBody SongReportResolutionDTO request) {
        return moderationService.resolveSongReport(reportId, request, admin);
    }
}
