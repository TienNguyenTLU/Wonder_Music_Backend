package com.ms.app.Security;

import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final JwtService jwtService;

    @Value("${app.oauth2.redirect-uri:http://localhost:3000/oauth2/callback}")
    private String redirectUri;

    public OAuth2LoginSuccessHandler(UsersRepository usersRepository,
                                     RoleRepository roleRepository,
                                     UserRoleRepository userRoleRepository,
                                     JwtService jwtService) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.jwtService = jwtService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");

        if (email == null || email.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Google account has no email");
            return;
        }

        User user = usersRepository.findByEmail(email).orElseGet(() -> {
            User created = new User();
            String baseUsername = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "_");
            String username = usersRepository.existsByUsername(baseUsername)
                    ? baseUsername + "_" + UUID.randomUUID().toString().substring(0, 6)
                    : baseUsername;
            created.setUsername(username);
            created.setEmail(email);
            created.setDisplayname(name != null && !name.isBlank() ? name : username);
            created.setAvatarUrl(picture);
            created.setPassword("");
            created.setCreatedAt(LocalDateTime.now());
            User saved = usersRepository.save(created);

            roleRepository.findByName("USER").ifPresent((Role role) -> {
                UserRole userRole = new UserRole();
                userRole.setUser(saved);
                userRole.setRole(role);
                userRoleRepository.save(userRole);
            });
            return saved;
        });

        String token = jwtService.generateToken(user.getUsername(), user.getId());
        String targetUrl = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("token", token)
                .build()
                .toUriString();

        response.sendRedirect(targetUrl);
    }
}
