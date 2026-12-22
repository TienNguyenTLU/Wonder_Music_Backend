package com.ms.app.controller;

import com.ms.app.dto.UserDTO;
import com.ms.app.model.User;
import com.ms.app.repository.ThemeProfileRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import com.ms.app.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;
    private final UserRoleRepository userRoleRepository;
    private final UsersRepository usersRepository;
    private final ThemeProfileRepository themeProfileRepository;

    public UserController(UserService userService,
                          UserRoleRepository userRoleRepository,
                          UsersRepository usersRepository,
                          ThemeProfileRepository themeProfileRepository) {
        this.userService = userService;
        this.userRoleRepository = userRoleRepository;
        this.usersRepository = usersRepository;
        this.themeProfileRepository = themeProfileRepository;
    }

    @PutMapping("/update")
    public ResponseEntity<User> updateUser(
            @RequestPart("user") UserDTO userDTO,
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "backgroundFile", required = false) MultipartFile backgroundFile
    ) throws IOException {
        User updatedUser = userService.update(userDTO, file, backgroundFile);
        return ResponseEntity.ok(updatedUser);
    }
    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(401).build();
        }
        User currentUser = (User) authentication.getPrincipal();
        UserDTO response = new UserDTO();
        response.setId(currentUser.getId());
        response.setDisplayname(currentUser.getDisplayname());
        response.setEmail(currentUser.getEmail());
        response.setAvatarUrl(currentUser.getAvatarUrl());
        response.setBackgroundUrl(currentUser.getBackgroundUrl());
        response.setBio(currentUser.getBio());
        response.setRoles(userRoleRepository.findRoleNamesByUserId(currentUser.getId()));
        response.setThemeProfileId(currentUser.getThemeProfileId());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/theme")
    public ResponseEntity<Map<String, Object>> updateThemePreference(@RequestBody Map<String, Long> body) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(401).build();
        }
        Long themeProfileId = body != null ? body.get("themeProfileId") : null;
        if (themeProfileId != null && !themeProfileRepository.existsById(themeProfileId)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Theme profile not found"));
        }
        User currentUser = (User) authentication.getPrincipal();
        currentUser.setThemeProfileId(themeProfileId);
        usersRepository.save(currentUser);
        return ResponseEntity.ok(Map.of("themeProfileId", themeProfileId != null ? themeProfileId : 0L));
    }
}
