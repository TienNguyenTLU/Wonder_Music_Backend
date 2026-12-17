package com.ms.app.service;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Genre;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.GenreRepository;
import com.ms.app.repository.SongRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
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
class SongServiceImplTest {
    @Mock private SongRepository songRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ArtistRepository artistRepository;
    @Mock private GenreRepository genreRepository;
    @InjectMocks private SongServiceImpl songService;

    @Test
    void createsPendingSongAndStoresCloudinaryUrls() throws Exception {
        User uploader = new User();
        uploader.setId(20L);
        SongUploadDTO input = new SongUploadDTO();
        input.setTitle("  New song  ");
        input.setGenreId(3L);
        input.setIsPublic(true);
        MockMultipartFile audio = new MockMultipartFile("audio", "track.mp3", "audio/mpeg",
                new byte[]{'I', 'D', '3', 1, 2, 3});
        MockMultipartFile cover = new MockMultipartFile("cover", "cover.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
        Genre genre = new Genre();
        genre.setId(3L);
        when(genreRepository.findById(3L)).thenReturn(Optional.of(genre));
        when(songRepository.saveAndFlush(any(Song.class))).thenAnswer(invocation -> {
            Song song = invocation.getArgument(0);
            song.setId(50L);
            return song;
        });
        when(cloudinaryService.uploadUserAudio(audio, 20L, 50L, true)).thenReturn(Map.of(
                "secure_url", "https://cdn.example/audio.mp3",
                "public_id", "MusicApp/Users/20/songs/50/audio",
                "duration", 180));
        when(cloudinaryService.uploadUserCover(cover, 20L, 50L, true)).thenReturn(Map.of(
                "secure_url", "https://cdn.example/cover.png",
                "public_id", "MusicApp/Users/20/songs/50/cover"));
        when(songRepository.save(any(Song.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Song result = songService.create(input, audio, cover, uploader);

        assertEquals("New song", result.getTitle());
        assertEquals("PENDING", result.getStatus());
        assertEquals("https://cdn.example/audio.mp3", result.getFileUrl());
        assertEquals("https://cdn.example/cover.png", result.getCoverUrl());
        assertEquals(180, result.getDuration());
    }

    @Test
    void rejectsInvalidAudioBeforeSavingSong() {
        MockMultipartFile audio = new MockMultipartFile("audio", "track.txt", "text/plain", new byte[]{1});
        MockMultipartFile cover = new MockMultipartFile("cover", "cover.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> songService.create(new SongUploadDTO(), audio, cover, new User()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
