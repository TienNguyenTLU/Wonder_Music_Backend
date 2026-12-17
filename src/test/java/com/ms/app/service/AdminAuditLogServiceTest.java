package com.ms.app.service;

import com.ms.app.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminAuditLogServiceTest {
    @Mock private JdbcTemplate jdbcTemplate;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsActionWithAuthenticatedActor() {
        User actor = new User();
        actor.setId(12L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(actor, null));

        new AdminAuditLogService(jdbcTemplate).record("SONG_APPROVED", "SONG", 99L);

        verify(jdbcTemplate).update(anyString(), org.mockito.ArgumentMatchers.eq(12L),
                org.mockito.ArgumentMatchers.eq("SONG_APPROVED"),
                org.mockito.ArgumentMatchers.eq("SONG"), org.mockito.ArgumentMatchers.eq(99L));
    }

    @Test
    void rejectsInvalidAuditPageSize() {
        assertThrows(ResponseStatusException.class,
                () -> new AdminAuditLogService(jdbcTemplate).list(0, 101));
    }
}
