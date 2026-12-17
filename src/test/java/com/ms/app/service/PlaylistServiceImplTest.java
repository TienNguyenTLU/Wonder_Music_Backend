package com.ms.app.service;

import com.ms.app.dto.PlaylistDTO;
import com.ms.app.model.Playlist;
import com.ms.app.model.User;
import com.ms.app.repository.PlaylistRepository;
import com.ms.app.repository.PlaylistSongRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaylistServiceImplTest {
    @Mock private PlaylistRepository playlistRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private PlaylistSongRepository playlistSongRepository;
    @InjectMocks private PlaylistServiceImpl playlistService;

    @Test
    void createsPlaylistAndUploadsImages() throws Exception {
        User owner = new User();
        owner.setId(20L);
        PlaylistDTO input = new PlaylistDTO();
        input.setName("Favorites");
        input.setDescription("My favorites");
        input.setIsPublic(true);
        MockMultipartFile cover = new MockMultipartFile("cover", "cover.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0, 0, 0, 0});
        when(cloudinaryService.uploadUserPlaylistImage(cover, 20L, false))
                .thenReturn(Map.of("secure_url", "https://cdn.example/cover.png"));
        when(playlistRepository.save(any(Playlist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Playlist result = playlistService.create(input, cover, null, owner);

        assertEquals("Favorites", result.getName());
        assertEquals("https://cdn.example/cover.png", result.getCoverUrl());
        assertEquals(Boolean.TRUE, result.getIsPublic());
        verify(playlistRepository).save(result);
    }

    @Test
    void rejectsPlaylistCreationForUnauthenticatedUser() {
        assertThrows(ResponseStatusException.class,
                () -> playlistService.create(new PlaylistDTO(), null, null, null));
    }

    @Test
    void returnsPrivatePlaylistToOwner() {
        User owner = new User();
        owner.setId(20L);
        Playlist playlist = new Playlist();
        playlist.setId(5L);
        playlist.setUser(owner);
        playlist.setIsPublic(false);
        when(playlistRepository.findById(5L)).thenReturn(Optional.of(playlist));

        assertEquals(playlist, playlistService.findById(5L, owner));
    }
}
