package com.ms.app.service;

import com.ms.app.Security.JwtService;
import com.ms.app.dto.LoginRequest;
import com.ms.app.dto.RegisterRequest;
import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UsersRepository usersRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleRepository userRoleRepository;

    @Test
    void registersUserWithEncodedPasswordAndUserRole() {
        RegisterRequest input = new RegisterRequest();
        input.setUsername("listener");
        input.setEmail("listener@example.com");
        input.setDisplayname("Listener");
        input.setPassword("secret");
        when(passwordEncoder.encode("secret")).thenReturn("encoded");
        when(usersRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(42L);
            return user;
        });
        Role role = new Role();
        role.setName("USER");
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(role));
        when(jwtService.generateToken("listener", 42L)).thenReturn("token");

        var response = authService().register(input);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(usersRepository).save(userCaptor.capture());
        assertEquals("encoded", userCaptor.getValue().getPassword());
        ArgumentCaptor<UserRole> roleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(roleCaptor.capture());
        assertEquals("USER", roleCaptor.getValue().getRole().getName());
        assertEquals("token", response.getToken());
    }

    @Test
    void rejectsDuplicateUsername() {
        RegisterRequest input = new RegisterRequest();
        input.setUsername("listener");
        when(usersRepository.existsByUsername("listener")).thenReturn(true);

        assertThrows(RuntimeException.class, () -> authService().register(input));
    }

    @Test
    void logsInWithMatchingPassword() {
        LoginRequest input = new LoginRequest();
        input.setUsername("listener");
        input.setPassword("secret");
        User user = new User();
        user.setId(42L);
        user.setUsername("listener");
        user.setPassword("encoded");
        when(usersRepository.findByUsername("listener")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(jwtService.generateToken("listener", 42L)).thenReturn("token");

        assertEquals("token", authService().login(input).getToken());
    }

    private AuthService authService() {
        return new AuthService(usersRepository, passwordEncoder, jwtService, roleRepository, userRoleRepository);
    }
}
