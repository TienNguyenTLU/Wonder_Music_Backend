package com.ms.app.config;

import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

@Component
@Profile("dev")
public class SeedAccounts implements ApplicationRunner {

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String userUsername;
    private final String userEmail;
    private final String userPassword;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;

    public SeedAccounts(
            UsersRepository usersRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.user.username}") String userUsername,
            @Value("${app.seed.user.email}") String userEmail,
            @Value("${app.seed.user.password}") String userPassword,
            @Value("${app.seed.admin.username}") String adminUsername,
            @Value("${app.seed.admin.email}") String adminEmail,
            @Value("${app.seed.admin.password}") String adminPassword) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userUsername = userUsername;
        this.userEmail = userEmail;
        this.userPassword = userPassword;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role userRole = getOrCreateRole("USER", "Default registered user role");
        Role adminRole = getOrCreateRole("ADMIN", "Administrator role");

        seedAccount(userUsername, userEmail, "Demo User", userPassword, userRole);
        seedAccount(adminUsername, adminEmail, "Demo Admin", adminPassword, adminRole);
    }

    private Role getOrCreateRole(String name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            return roleRepository.save(role);
        });
    }

    private void seedAccount(
            String username, String email, String displayName, String rawPassword, Role role) {
        Optional<User> byUsername = usersRepository.findByUsername(username);
        Optional<User> byEmail = usersRepository.findByEmail(email);

        if (byUsername.isPresent()) {
            if (byEmail.isPresent()
                    && !Objects.equals(byUsername.get().getId(), byEmail.get().getId())) {
                throw new IllegalStateException(
                        "Cannot seed account '" + username + "': username or email is already in use.");
            }
            assignRoleIfMissing(byUsername.get(), role);
            return;
        }

        if (byEmail.isPresent()) {
            throw new IllegalStateException(
                    "Cannot seed account '" + username + "': username or email is already in use.");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setDisplayname(displayName);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setCreatedAt(LocalDateTime.now());
        usersRepository.save(user);
        assignRoleIfMissing(user, role);
    }

    private void assignRoleIfMissing(User user, Role role) {
        if (!userRoleRepository.existsByUserAndRole(user, role)) {
            UserRole assignment = new UserRole();
            assignment.setUser(user);
            assignment.setRole(role);
            userRoleRepository.save(assignment);
        }
    }
}
