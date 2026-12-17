package com.ms.app.service;

import com.ms.app.dto.UserNotificationDTO;
import com.ms.app.model.User;
import com.ms.app.model.UserNotification;
import com.ms.app.repository.UserNotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserNotificationServiceTest {
    @Mock private UserNotificationRepository repository;
    @InjectMocks private UserNotificationService notificationService;

    @Test
    void listsNotificationsAsDtos() {
        User user = new User();
        user.setId(10L);
        UserNotification notification = notification("Title", "Message");
        when(repository.findByUser_IdOrderByCreatedAtDesc(10L, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(notification), PageRequest.of(0, 20), 1));

        List<UserNotificationDTO> result =
                notificationService.list(user, 0, 20).getContent();

        assertEquals("Title", result.get(0).getTitle());
        assertEquals("Message", result.get(0).getMessage());
        assertTrue(result.get(0).isRead());
    }

    @Test
    void rejectsInvalidPagination() {
        User user = new User();
        user.setId(10L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> notificationService.list(user, 0, 51));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void marksOwnedNotificationAsRead() {
        User user = new User();
        user.setId(10L);
        UserNotification notification = notification("Title", "Message");
        notification.setId(5L);
        notification.setRead(false);
        when(repository.findByIdAndUser_Id(5L, 10L)).thenReturn(Optional.of(notification));
        when(repository.save(any(UserNotification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserNotificationDTO result = notificationService.markRead(user, 5L);

        assertTrue(result.isRead());
        verify(repository).save(notification);
    }

    @Test
    void returnsNotFoundForUnknownNotification() {
        User user = new User();
        user.setId(10L);
        when(repository.findByIdAndUser_Id(5L, 10L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> notificationService.markRead(user, 5L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void returnsUnreadCount() {
        User user = new User();
        user.setId(10L);
        when(repository.countByUser_IdAndReadFalse(10L)).thenReturn(3L);

        assertEquals(3L, notificationService.unreadCount(user));
    }

    private UserNotification notification(String title, String message) {
        UserNotification notification = new UserNotification();
        notification.setId(1L);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(true);
        notification.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        return notification;
    }
}
