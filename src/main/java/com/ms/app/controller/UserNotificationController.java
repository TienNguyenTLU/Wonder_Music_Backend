package com.ms.app.controller;

import com.ms.app.dto.UserNotificationDTO;
import com.ms.app.model.User;
import com.ms.app.service.UserNotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications/me")
public class UserNotificationController {
    private final UserNotificationService notificationService;

    public UserNotificationController(UserNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Page<UserNotificationDTO> list(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return notificationService.list(user, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal User user) {
        return Map.of("count", notificationService.unreadCount(user));
    }

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.OK)
    public UserNotificationDTO markRead(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return notificationService.markRead(user, id);
    }
}
