package com.ms.app.service;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import com.ms.app.repository.GenreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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
class GenreServiceImplTest {
    @Mock private GenreRepository genreRepository;
    @Mock private AdminAuditLogService auditLogService;
    @InjectMocks private GenreServiceImpl genreService;

    @Test
    void createsGenreWithTrimmedNameAndAuditLog() {
        GenreDTO input = genreDto("  Rock  ", "Rock music");
        when(genreRepository.save(any(Genre.class))).thenAnswer(invocation -> {
            Genre saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        Genre created = genreService.create(input);

        assertEquals("Rock", created.getName());
        assertEquals("Rock music", created.getDescription());
        verify(auditLogService).record("GENRE_CREATED", "GENRE", 7L);
    }

    @Test
    void rejectsInvalidGenreName() {
        GenreDTO input = genreDto("   ", null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> genreService.create(input));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void updatesExistingGenre() {
        Genre existing = new Genre();
        existing.setId(4L);
        existing.setName("Old");
        when(genreRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(genreRepository.save(any(Genre.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Genre updated = genreService.update(4L, genreDto("  Jazz  ", "Jazz music"));

        assertEquals("Jazz", updated.getName());
        assertEquals("Jazz music", updated.getDescription());
        verify(auditLogService).record("GENRE_UPDATED", "GENRE", 4L);
    }

    @Test
    void returnsNotFoundForUnknownGenre() {
        when(genreRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> genreService.findById(99L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void returnsGenrePage() {
        PageImpl<Genre> page = new PageImpl<>(List.of(new Genre()), PageRequest.of(0, 20), 1);
        when(genreRepository.findAll(PageRequest.of(0, 20))).thenReturn(page);

        assertEquals(1, genreService.findAll(PageRequest.of(0, 20)).getTotalElements());
    }

    private GenreDTO genreDto(String name, String description) {
        GenreDTO dto = new GenreDTO();
        dto.setName(name);
        dto.setDescription(description);
        return dto;
    }
}
