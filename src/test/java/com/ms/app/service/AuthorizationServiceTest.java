package com.ms.app.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ms.app.dto.FollowDTO;
import com.ms.app.dto.PlaylistDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.Follow;
import com.ms.app.model.Playlist;
import com.ms.app.model.PlaylistSong;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.FollowRepository;
import com.ms.app.repository.HistoryRepository;
import com.ms.app.repository.PlaylistRepository;
import com.ms.app.repository.PlaylistSongRepository;
import com.ms.app.repository.SongRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {
    @Mock private PlaylistRepository playlistRepository;
    @Mock private PlaylistSongRepository playlistSongRepository;
    @Mock private SongRepository songRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private HistoryRepository historyRepository;
    @Mock private FollowRepository followRepository;
    @Mock private ArtistRepository artistRepository;

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsUpdatingAnotherUsersPlaylist() {
        User owner = user(1L);
        Playlist playlist = new Playlist();
        playlist.setId(50L);
        playlist.setUser(owner);
        when(playlistRepository.findById(50L)).thenReturn(Optional.of(playlist));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> playlistService().update(50L, new PlaylistDTO(), null, null, user(2L)));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(playlistRepository, never()).save(any(Playlist.class));
    }

    @Test
    void rejectsDeletingAnotherUsersPlaylistSong() {
        Playlist playlist = new Playlist();
        playlist.setUser(user(1L));
        PlaylistSong item = new PlaylistSong();
        item.setPlaylist(playlist);
        when(playlistSongRepository.findById(70L)).thenReturn(Optional.of(item));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> playlistSongService().deleteById(70L, user(2L)));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(playlistSongRepository, never()).delete(item);
    }

    @Test
    void rejectsReadingAnotherUsersHistory() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new HistoryServiceImpl(historyRepository).findByUser(1L, user(2L), PageRequest.of(0, 20)));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(historyRepository, never()).findByUserIdOrderByListenedAtDesc(any(), any());
    }

    @Test
    void createsFollowForRequesterInsteadOfClientSuppliedUser() {
        User requester = user(2L);
        Artist artist = new Artist();
        artist.setId(20L);
        FollowDTO input = new FollowDTO();
        input.setUserId(1L);
        input.setArtistId(20L);
        when(artistRepository.findById(20L)).thenReturn(Optional.of(artist));

        new FollowServiceImpl(followRepository, artistRepository).create(input, requester);

        ArgumentCaptor<Follow> saved = ArgumentCaptor.forClass(Follow.class);
        verify(followRepository).save(saved.capture());
        assertEquals(requester.getId(), saved.getValue().getUser().getId());
    }

    @Test
    void followResponsesDoNotExposeFollowerDetails() throws Exception {
        Follow follow = new Follow();
        follow.setUser(user(1L));

        String json = new ObjectMapper().writeValueAsString(follow);

        assertFalse(json.contains("\"user\""));
    }

    private PlaylistServiceImpl playlistService() {
        return new PlaylistServiceImpl(playlistRepository, cloudinaryService, playlistSongRepository);
    }

    private PlaylistSongServiceImpl playlistSongService() {
        return new PlaylistSongServiceImpl(playlistSongRepository, playlistRepository, songRepository);
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}
