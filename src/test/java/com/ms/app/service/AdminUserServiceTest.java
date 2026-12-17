package com.ms.app.service;

import com.ms.app.dto.ArtistRequestDecisionDTO;
import com.ms.app.dto.ArtistRequestSubmissionDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.ArtistRequest;
import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.ArtistRequestRepository;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {
    @Mock private UsersRepository usersRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private ArtistRequestRepository artistRequestRepository;
    @Mock private ArtistRepository artistRepository;
    @Mock private AdminAuditLogService auditLogService;
    @InjectMocks private AdminUserService adminUserService;

    @Test
    void submitsArtistRequestUsingDisplayNameFallback() {
        User user = new User();
        user.setId(10L);
        user.setUsername("listener");
        user.setDisplayname("Listener Name");
        when(userRoleRepository.findRoleNamesByUserId(10L)).thenReturn(List.of("USER"));
        when(artistRequestRepository.existsByUser_IdAndStatus(10L, "PENDING")).thenReturn(false);
        when(artistRequestRepository.save(any(ArtistRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArtistRequestSubmissionDTO input = new ArtistRequestSubmissionDTO();
        input.setBio("New artist");

        var result = adminUserService.submitArtistRequest(user, input);

        assertEquals("Listener Name", result.getName());
        assertEquals("PENDING", result.getStatus());
    }

    @Test
    void rejectsDuplicatePendingArtistRequest() {
        User user = new User();
        user.setId(10L);
        when(userRoleRepository.findRoleNamesByUserId(10L)).thenReturn(List.of("USER"));
        when(artistRequestRepository.existsByUser_IdAndStatus(10L, "PENDING")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> adminUserService.submitArtistRequest(user, new ArtistRequestSubmissionDTO()));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void approvesArtistRequestAndCreatesArtistProfile() {
        User user = new User();
        user.setId(10L);
        user.setUsername("listener");
        ArtistRequest request = new ArtistRequest();
        request.setId(5L);
        request.setUser(user);
        request.setName("My Artist");
        request.setStatus("PENDING");
        Role artistRole = new Role();
        artistRole.setName("ARTIST");
        when(artistRequestRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
        when(roleRepository.findByName("ARTIST")).thenReturn(Optional.of(artistRole));
        when(userRoleRepository.existsByUserAndRole(user, artistRole)).thenReturn(false);
        when(artistRepository.findFirstByUserIdOrderByIdAsc(10L)).thenReturn(Optional.empty());
        when(artistRepository.save(any(Artist.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(artistRequestRepository.save(any(ArtistRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = adminUserService.approveArtistRequest(5L);

        assertEquals("APPROVED", result.getStatus());
        verify(userRoleRepository).save(any());
        verify(auditLogService).record("ARTIST_REQUEST_APPROVED", "ARTIST_REQUEST", 5L);
    }

    @Test
    void declinesArtistRequestWithReason() {
        User user = new User();
        user.setId(10L);
        user.setUsername("listener");
        ArtistRequest request = new ArtistRequest();
        request.setId(5L);
        request.setUser(user);
        request.setName("Artist");
        request.setStatus("PENDING");
        when(artistRequestRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
        when(artistRequestRepository.save(any(ArtistRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArtistRequestDecisionDTO input = new ArtistRequestDecisionDTO();
        input.setReason("  Not enough evidence  ");

        var result = adminUserService.declineArtistRequest(5L, input);

        assertEquals("DECLINED", result.getStatus());
        assertEquals("Not enough evidence", request.getResolutionNote());
    }
}
