package com.ms.app.service;

import com.ms.app.dto.ArtistDTO;
import com.ms.app.model.Artist;
import com.ms.app.repository.ArtistRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArtistServiceImplTest {
    @Mock private ArtistRepository artistRepository;
    @InjectMocks private ArtistServiceImpl artistService;

    @Test
    void createsArtist() {
        ArtistDTO input = artistDto("The Band", "Bio", "avatar.png");
        when(artistRepository.save(any(Artist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Artist created = artistService.create(input);

        assertEquals("The Band", created.getName());
        assertEquals("Bio", created.getBio());
        assertEquals("avatar.png", created.getAvatarUrl());
        assertEquals(java.time.LocalDateTime.now().toLocalDate(),
                created.getCreatedAt().toLocalDate());
    }

    @Test
    void updatesExistingArtist() {
        Artist existing = new Artist();
        existing.setName("Old");
        when(artistRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(artistRepository.save(any(Artist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Artist updated = artistService.update(3L, artistDto("New", "New bio", "new.png"));

        assertEquals("New", updated.getName());
        assertEquals("New bio", updated.getBio());
        assertEquals("new.png", updated.getAvatarUrl());
        verify(artistRepository).save(existing);
    }

    @Test
    void findByIdReturnsNullWhenMissing() {
        when(artistRepository.findById(100L)).thenReturn(Optional.empty());

        assertNull(artistService.findById(100L));
    }

    @Test
    void findsAllArtists() {
        PageImpl<Artist> page = new PageImpl<>(List.of(new Artist()), PageRequest.of(0, 10), 1);
        when(artistRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);

        assertEquals(1, artistService.findAll(PageRequest.of(0, 10)).getTotalElements());
    }

    private ArtistDTO artistDto(String name, String bio, String avatarUrl) {
        ArtistDTO dto = new ArtistDTO();
        dto.setName(name);
        dto.setBio(bio);
        dto.setAvatarUrl(avatarUrl);
        return dto;
    }
}
