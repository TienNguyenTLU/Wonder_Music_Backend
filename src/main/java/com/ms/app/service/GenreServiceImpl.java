package com.ms.app.service;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import com.ms.app.repository.GenreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class GenreServiceImpl implements GenreService {
    private static final long MAX_COVER_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> IMAGE_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/avif"
    );

    private final GenreRepository repo;
    private final CloudinaryService cloudinaryService;
    private final AdminAuditLogService auditLogService;

    public GenreServiceImpl(GenreRepository repo, CloudinaryService cloudinaryService, AdminAuditLogService auditLogService) {
        this.repo = repo;
        this.cloudinaryService = cloudinaryService;
        this.auditLogService = auditLogService;
    }

    @Override
    public Genre create(GenreDTO genre, MultipartFile image) throws IOException {
        validateName(genre.getName());
        String imageUrl = uploadCover(image);

        Genre newGenre = new Genre();
        newGenre.setName(genre.getName().trim());
        newGenre.setDescription(genre.getDescription());
        newGenre.setImageUrl(imageUrl);
        Genre saved = repo.save(newGenre);
        auditLogService.record("GENRE_CREATED", "GENRE", saved.getId());
        return saved;
    }

    @Override
    public Genre update(Long id, GenreDTO genre) {
        Genre existing = findGenre(id);
        requireExistingCover(existing);
        return saveUpdate(existing, genre);
    }

    @Override
    public Genre update(Long id, GenreDTO genre, MultipartFile image) throws IOException {
        validateName(genre.getName());
        Genre existing = findGenre(id);
        String previousImageUrl = existing.getImageUrl();
        if (image == null || image.isEmpty()) {
            requireExistingCover(existing);
            return saveUpdate(existing, genre);
        }

        existing.setName(genre.getName().trim());
        existing.setDescription(genre.getDescription());
        existing.setImageUrl(uploadCover(image));
        Genre saved = repo.save(existing);
        auditLogService.record("GENRE_UPDATED", "GENRE", saved.getId());
        deletePreviousCover(previousImageUrl, saved.getImageUrl());
        return saved;
    }

    @Override
    public void delete(Long id) {
        Genre genre = findGenre(id);
        repo.delete(genre);
        auditLogService.record("GENRE_DELETED", "GENRE", id);
        deletePreviousCover(genre.getImageUrl(), null);
    }

    @Override
    public List<Genre> findAll() {
        return repo.findAll();
    }

    @Override
    public Genre findById(Long id) {
        return findGenre(id);
    }

    private Genre saveUpdate(Genre existing, GenreDTO genre) {
        validateName(genre.getName());
        existing.setName(genre.getName().trim());
        existing.setDescription(genre.getDescription());
        Genre saved = repo.save(existing);
        auditLogService.record("GENRE_UPDATED", "GENRE", saved.getId());
        return saved;
    }

    private Genre findGenre(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Genre not found"));
    }

    private void validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Genre name must contain 1 to 120 characters");
        }
    }

    private void requireExistingCover(Genre genre) {
        if (genre.getImageUrl() == null || genre.getImageUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A genre cover image is required");
        }
    }

    private String uploadCover(MultipartFile image) throws IOException {
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A genre cover image is required");
        }
        String contentType = image.getContentType();
        if (contentType == null || !IMAGE_CONTENT_TYPES.contains(contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Genre cover must be a JPEG, PNG, WebP, GIF or AVIF image");
        }
        if (image.getSize() > MAX_COVER_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Genre cover must be 10 MB or smaller");
        }

        Map result = cloudinaryService.uploadGenreImage(image);
        Object secureUrl = result.get("secure_url");
        if (secureUrl == null) {
            throw new IllegalStateException("Cloudinary did not return the genre cover URL");
        }
        return secureUrl.toString();
    }

    private void deletePreviousCover(String previousUrl, String currentUrl) {
        if (previousUrl == null || previousUrl.isBlank() || previousUrl.equals(currentUrl)) return;
        String publicId = cloudinaryService.extractPublicID(previousUrl);
        if (publicId.isBlank()) return;
        try {
            cloudinaryService.deleteImage(publicId);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Genre was saved, but its previous cover could not be removed from Cloudinary", exception);
        }
    }
}
