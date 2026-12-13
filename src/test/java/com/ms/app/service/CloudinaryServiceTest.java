package com.ms.app.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceTest {
    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private CloudinaryService cloudinaryService;

    @BeforeEach
    void setUp() {
        cloudinaryService = new CloudinaryService();
        ReflectionTestUtils.setField(cloudinaryService, "cloudinary", cloudinary);
        when(cloudinary.uploader()).thenReturn(uploader);
    }

    @Test
    void privateAudioUsesRequestedFolderAndAuthenticatedDelivery() throws Exception {
        Map<String, Object> config = new HashMap<>();
        config.put("cloud_name", "test-cloud");
        config.put("api_key", "key");
        config.put("api_secret", "secret");
        when(cloudinary.url()).thenReturn(new Cloudinary(config).url());
        MockMultipartFile file = new MockMultipartFile("file", "track.mp3", "audio/mpeg", new byte[]{1, 2, 3});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "public_id", "MusicApp/Users/42/songs/18/audio",
                "version", 123L,
                "secure_url", "https://cdn.example/original.mp3"));

        Map uploaded = cloudinaryService.uploadUserAudio(file, 42L, 18L, false);

        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(byte[].class), options.capture());
        assertEquals("MusicApp/Users/42/songs/18", options.getValue().get("folder"));
        assertEquals("video", options.getValue().get("resource_type"));
        assertEquals("authenticated", options.getValue().get("type"));
        assertTrue(((String) uploaded.get("secure_url")).contains("/video/authenticated/s--"));
    }

    @Test
    void publicCoverUsesUsersCoverFolderAndUploadDelivery() throws Exception {
        MockMultipartFile file = new MockMultipartFile("image", "cover.png", "image/png", new byte[]{1, 2, 3});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "public_id", "MusicApp/Users/42/songs/18/cover",
                "version", 124L,
                "secure_url", "https://cdn.example/cover.png"));

        cloudinaryService.uploadUserCover(file, 42L, 18L, true);

        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(byte[].class), options.capture());
        assertEquals("MusicApp/Users/42/songs/18", options.getValue().get("folder"));
        assertEquals("image", options.getValue().get("resource_type"));
        assertEquals("upload", options.getValue().get("type"));
    }

    @Test
    void profileImageUsesTheSameUserRoot() throws Exception {
        MockMultipartFile file = new MockMultipartFile("image", "avatar.png", "image/png", new byte[]{1, 2, 3});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://cdn.example/avatar.png"));

        cloudinaryService.uploadUserProfileImage(file, 42L, false);

        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(byte[].class), options.capture());
        assertEquals("MusicApp/Users/42/profile/avatar", options.getValue().get("folder"));
        assertEquals("image", options.getValue().get("resource_type"));
    }

    @Test
    void playlistImageUsesTheSameUserRoot() throws Exception {
        MockMultipartFile file = new MockMultipartFile("image", "playlist.png", "image/png", new byte[]{1, 2, 3});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://cdn.example/playlist.png"));

        cloudinaryService.uploadUserPlaylistImage(file, 42L, true);

        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(byte[].class), options.capture());
        assertEquals("MusicApp/Users/42/playlists/wallpapers", options.getValue().get("folder"));
        assertEquals("image", options.getValue().get("resource_type"));
    }

    @Test
    void directUploadUsesTheSameUserRoot() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "track.mp3", "audio/mpeg", new byte[]{1, 2, 3});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://cdn.example/track.mp3"));

        cloudinaryService.uploadUserFile(file, 42L);

        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(byte[].class), options.capture());
        assertEquals("MusicApp/Users/42/uploads", options.getValue().get("folder"));
        assertEquals("auto", options.getValue().get("resource_type"));
    }

}
