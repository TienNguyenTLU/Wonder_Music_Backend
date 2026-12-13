package com.ms.app.service;

import com.ms.app.dto.UserDTO;
import com.ms.app.model.User;
import com.ms.app.repository.UsersRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UsersRepository userRepository;

    @Mock
    private CloudinaryService cloudinaryService;

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updatesProfileDetailsAndUploadsBothProfileImages() throws Exception {
        User user = new User();
        user.setId(42L);
        user.setUsername("listener");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
        UserDTO input = new UserDTO();
        input.setDisplayname("  New name  ");
        input.setBio("  New bio  ");
        byte[] pngHeader = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] jpegHeader = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
        MockMultipartFile avatar = new MockMultipartFile("file", "avatar.png", "image/png", pngHeader);
        MockMultipartFile background = new MockMultipartFile("backgroundFile", "background.jpg", "image/jpeg", jpegHeader);
        when(cloudinaryService.uploadUserProfileImage(avatar, 42L, false)).thenReturn(Map.of("secure_url", "https://cdn.example/avatar.png"));
        when(cloudinaryService.uploadUserProfileImage(background, 42L, true)).thenReturn(Map.of("secure_url", "https://cdn.example/background.jpg"));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = new UserServiceImpl(userRepository, cloudinaryService).update(input, avatar, background);

        assertEquals("New name", saved.getDisplayname());
        assertEquals("New bio", saved.getBio());
        assertEquals("https://cdn.example/avatar.png", saved.getAvatarUrl());
        assertEquals("https://cdn.example/background.jpg", saved.getBackgroundUrl());
        verify(userRepository).save(user);
    }

    @Test
    void rejectsUnsupportedProfileImageBeforeSaving() throws Exception {
        User user = new User();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
        UserDTO input = new UserDTO();
        input.setDisplayname("Listener");
        MockMultipartFile avatar = new MockMultipartFile("file", "avatar.txt", "text/plain", new byte[]{1});

        assertThrows(ResponseStatusException.class,
                () -> new UserServiceImpl(userRepository, cloudinaryService).update(input, avatar, null));

        verify(userRepository, never()).save(any(User.class));
        verify(cloudinaryService, never()).uploadUserProfileImage(any(), any(), anyBoolean());
    }

    @Test
    void rejectsImageWhoseContentDoesNotMatchItsMimeType() throws Exception {
        User user = new User();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
        UserDTO input = new UserDTO();
        input.setDisplayname("Listener");
        MockMultipartFile avatar = new MockMultipartFile("file", "avatar.png", "image/png", new byte[]{1});

        assertThrows(ResponseStatusException.class,
                () -> new UserServiceImpl(userRepository, cloudinaryService).update(input, avatar, null));

        verify(userRepository, never()).save(any(User.class));
        verify(cloudinaryService, never()).uploadUserProfileImage(any(), any(), anyBoolean());
    }
}
