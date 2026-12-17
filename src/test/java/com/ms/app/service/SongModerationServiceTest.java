package com.ms.app.service;

import com.ms.app.dto.SongReviewDecisionDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.SongRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SongModerationServiceTest {
    @Mock private SongRepository songRepository;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private AdminAuditLogService auditLogService;
    @InjectMocks private SongModerationService moderationService;

    @Test
    void approvesPendingSong() {
        User admin = new User();
        admin.setId(1L);
        Song song = pendingSong();
        when(songRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(song));
        when(songRepository.save(any(Song.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = moderationService.approveSong(50L, admin);

        assertEquals("ACTIVE", result.getStatus());
        assertEquals(admin, song.getModeratedBy());
        verify(auditLogService).record("SONG_APPROVED", "SONG", 50L);
    }

    @Test
    void declinesPendingSongWithReason() {
        User admin = new User();
        admin.setId(1L);
        Song song = pendingSong();
        when(songRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(song));
        when(songRepository.save(any(Song.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SongReviewDecisionDTO input = new SongReviewDecisionDTO();
        input.setReason("copyright");
        input.setNote("  Rights issue  ");

        var result = moderationService.declineSong(50L, input, admin);

        assertEquals("DECLINED", result.getStatus());
        assertEquals("COPYRIGHT", result.getModerationReason());
        assertEquals("Rights issue", result.getModerationNote());
        verify(auditLogService).record("SONG_DECLINED", "SONG", 50L);
    }

    @Test
    void rejectsAlreadyReviewedSong() {
        Song song = pendingSong();
        song.setStatus("ACTIVE");
        when(songRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(song));

        assertThrows(ResponseStatusException.class,
                () -> moderationService.approveSong(50L, new User()));
    }

    private Song pendingSong() {
        Song song = new Song();
        song.setId(50L);
        song.setTitle("Song");
        song.setStatus("PENDING");
        return song;
    }
}
