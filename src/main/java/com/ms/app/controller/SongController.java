package com.ms.app.controller;

import com.ms.app.dto.SongDTO;
import com.ms.app.dto.SongUploadDTO;
import com.ms.app.dto.SongRatingDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.service.SongRatingService;
import com.ms.app.service.SongService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/songs")
public class SongController {
    private final SongService service;
    private final SongRatingService ratingService;
    public SongController(SongService service, SongRatingService ratingService) {
        this.service = service;
        this.ratingService = ratingService;
    }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Song> create(
            @AuthenticationPrincipal User uploader,
            @Valid @RequestPart("song") SongUploadDTO song,
            @RequestPart("file") MultipartFile file,
            @RequestPart("image") MultipartFile image
    ) {
        try {
            Song newSong = service.create(song, file, image, uploader);
            return ResponseEntity.status(201).body(newSong);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal User requester) {
        try {
            service.delete(id, requester);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    @GetMapping
    public Page<SongDTO> all(
            @RequestParam(required = false) String query,
            @PageableDefault(sort = "releaseDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(query, pageable).map(this::toDTO);
    }
    @GetMapping("/{id}")
    public SongDTO get(@PathVariable Long id) {
        return toDTO(service.findById(id));
    }
    @GetMapping("/{id}/rating")
    public SongRatingDTO getRating(@PathVariable Long id, @AuthenticationPrincipal User requester) {
        return ratingService.getRating(id, requester);
    }
    @PutMapping("/{id}/rating")
    public SongRatingDTO rate(@PathVariable Long id, @RequestBody SongRatingRequest request,
                              @AuthenticationPrincipal User requester) {
        return ratingService.rate(id, request.rating(), requester);
    }
    @GetMapping("/user_id/{userId}")
    public Page<SongDTO> getByUserId(@PathVariable Long userId, Pageable pageable) {
        return service.findByUserId(userId, pageable).map(this::toDTO);
    }
    @GetMapping("/user/{username}")
    public Page<SongDTO> getByUsername(@PathVariable String username, Pageable pageable) {
        return service.findByUsername(username, pageable).map(this::toDTO);
    }
    @GetMapping("/genre/{id}")
    public Page<SongDTO> getByGenreId(@PathVariable Long id, Pageable pageable) {
        return service.findByGenreId(id, pageable).map(this::toDTO);
    }
    @GetMapping("/artist/{id}")
    public Page<SongDTO> getByArtistId(@PathVariable Long id, Pageable pageable) {
        return service.findByArtistId(id, pageable).map(this::toDTO);
    }

    private SongDTO toDTO(Song song) {
        SongDTO dto = new SongDTO();
        dto.setId(song.getId());
        dto.setTitle(song.getTitle());
        dto.setDescription(song.getDescription());
        dto.setFileUrl(song.getFileUrl());
        dto.setCoverUrl(song.getCoverUrl());
        dto.setDuration(song.getDuration());
        dto.setStatus(song.getStatus());
        dto.setPublic(song.isPublic());
        dto.setCreatedAt(song.getCreatedAt());
        dto.setReleaseDate(song.getReleaseDate());
        if (song.getUser() != null) {
            dto.setUserId(song.getUser().getId());
            dto.setUploaderUsername(song.getUser().getUsername());
        }
        if (song.getArtist() != null) {
            dto.setArtistId(song.getArtist().getId());
            dto.setArtistName(song.getArtist().getName());
        }
        if (song.getGenre() != null) {
            dto.setGenreId(song.getGenre().getId());
            dto.setGenreName(song.getGenre().getName());
        }
        return dto;
    }

    public record SongRatingRequest(Integer rating) {}
}
