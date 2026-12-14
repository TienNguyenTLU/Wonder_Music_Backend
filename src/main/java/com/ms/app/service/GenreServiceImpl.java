package com.ms.app.service;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import com.ms.app.repository.GenreRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GenreServiceImpl implements GenreService {
    private final GenreRepository repo;
    private final AdminAuditLogService auditLogService;

    public GenreServiceImpl(GenreRepository repo, AdminAuditLogService auditLogService) {
        this.repo = repo;
        this.auditLogService = auditLogService;
    }

    @Override
    public Genre create(GenreDTO genre) {
        validateName(genre.getName());

        Genre newGenre = new Genre();
        newGenre.setName(genre.getName().trim());
        newGenre.setDescription(genre.getDescription());
        Genre saved = repo.save(newGenre);
        auditLogService.record("GENRE_CREATED", "GENRE", saved.getId());
        return saved;
    }

    @Override
    public Genre update(Long id, GenreDTO genre) {
        Genre existing = findGenre(id);
        return saveUpdate(existing, genre);
    }

    @Override
    public void delete(Long id) {
        repo.delete(findGenre(id));
        auditLogService.record("GENRE_DELETED", "GENRE", id);
    }

    @Override
    public Page<Genre> findAll(Pageable pageable) {
        return repo.findAll(pageable);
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

}
