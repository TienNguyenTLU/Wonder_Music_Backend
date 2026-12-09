package com.ms.app.service;

import com.ms.app.dto.AuthResponse;
import com.ms.app.dto.LoginRequest;
import com.ms.app.dto.RegisterRequest;
import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UsersRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.Security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UsersRepository userRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final RoleRepository roleRepo;
    private final UserRoleRepository userRoleRepo;

    public AuthService(
            UsersRepository userRepo,
            PasswordEncoder encoder,
            JwtService jwtService,
            RoleRepository roleRepo,
            UserRoleRepository userRoleRepo) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
    }
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByUsername(req.getUsername()))
            throw new RuntimeException("Username already exists");
        if (userRepo.existsByEmail(req.getEmail()))
            throw new RuntimeException("Email already exists");
        User u = new User();
        u.setUsername(req.getUsername());
        u.setEmail(req.getEmail());
        u.setDisplayname(req.getDisplayname());
        u.setPassword(encoder.encode(req.getPassword()));
        u.setCreatedAt(LocalDateTime.now());
        userRepo.save(u);
        Role userRole = roleRepo.findByName("USER")
                .orElseThrow(() -> new IllegalStateException("Default USER role is missing."));
        UserRole assignment = new UserRole();
        assignment.setUser(u);
        assignment.setRole(userRole);
        userRoleRepo.save(assignment);
        return new AuthResponse(jwtService.generateToken(u.getUsername(), u.getId()));
    }

    public AuthResponse login(LoginRequest req) {
        User u = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!encoder.matches(req.getPassword(), u.getPassword()))
            throw new RuntimeException("Invalid credentials");

        return new AuthResponse(jwtService.generateToken(u.getUsername(), u.getId()));
    }
}
