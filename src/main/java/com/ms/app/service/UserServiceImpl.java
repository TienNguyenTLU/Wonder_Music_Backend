package com.ms.app.service;

import com.ms.app.repository.UsersRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.ms.app.dto.UserDTO;
import com.ms.app.model.User;

import java.io.IOException;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {
    private final UsersRepository userRepository;
    private final CloudinaryService cloudinaryService;
    public UserServiceImpl(UsersRepository userRepository, CloudinaryService cloudinaryService) {
        this.userRepository = userRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @Override
    public User update(UserDTO user, MultipartFile avatarFile, MultipartFile backgroundFile) throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication.getPrincipal();
        User current_User;
        if(principal instanceof User) {
            current_User = (User) principal;
        } else {
            String email = authentication.getName();
            current_User = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            current_User.setEmail(user.getEmail().trim());
        }
        if (user.getDisplayname() == null || user.getDisplayname().isBlank() || user.getDisplayname().trim().length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Display name must contain 1 to 120 characters");
        }
        if (user.getBio() != null && user.getBio().length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must be 1000 characters or fewer");
        }
        current_User.setDisplayname(user.getDisplayname().trim());
        current_User.setBio(user.getBio() == null || user.getBio().isBlank() ? null : user.getBio().trim());
        if (avatarFile != null && !avatarFile.isEmpty()) {
            current_User.setAvatarUrl(uploadProfileImage(avatarFile, current_User.getId(), false));
        }
        if (backgroundFile != null && !backgroundFile.isEmpty()) {
            current_User.setBackgroundUrl(uploadProfileImage(backgroundFile, current_User.getId(), true));
        }
        return userRepository.save(current_User);
    }

    private String uploadProfileImage(MultipartFile file, Long userId, boolean background) throws IOException {
        ImageUploadValidator.validate(file);
        Map result = cloudinaryService.uploadUserProfileImage(file, userId, background);
        Object secureUrl = result.get("secure_url");
        if (secureUrl == null) {
            throw new IllegalStateException("Cloudinary did not return a secure profile image URL");
        }
        return secureUrl.toString();
    }
}
