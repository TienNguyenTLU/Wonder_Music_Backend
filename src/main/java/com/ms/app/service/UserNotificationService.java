package com.ms.app.service;

import com.ms.app.dto.UserNotificationDTO;
import com.ms.app.model.User;
import com.ms.app.model.UserNotification;
import com.ms.app.repository.UserNotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserNotificationService {
    private final UserNotificationRepository repository;

    public UserNotificationService(UserNotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<UserNotificationDTO> list(User user, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 50");
        }
        return repository.findByUser_IdOrderByCreatedAtDesc(user.getId(), PageRequest.of(page, size))
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return repository.countByUser_IdAndReadFalse(user.getId());
    }

    @Transactional
    public UserNotificationDTO markRead(User user, Long notificationId) {
        UserNotification notification = repository.findByIdAndUser_Id(notificationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.setRead(true);
        return toDTO(repository.save(notification));
    }

    private UserNotificationDTO toDTO(UserNotification notification) {
        UserNotificationDTO dto = new UserNotificationDTO();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setRead(notification.isRead());
        dto.setCreatedAt(notification.getCreatedAt());
        return dto;
    }
}
