package com.ms.app.controller;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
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
    public SongController(SongService service) {
        this.service = service;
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
    public Page<Song> all(
            @RequestParam(required = false) String query,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(query, pageable);
    }
    @GetMapping("/{id}")
    public Song get(@PathVariable Long id) {
        return service.findById(id);
    }
    @GetMapping("/user_id/{userId}")
    public Page<Song> getByUserId(@PathVariable Long userId, Pageable pageable) {
        return service.findByUserId(userId, pageable);
    }
    @GetMapping("/user/{username}")
    public Page<Song> getByUsername(@PathVariable String username, Pageable pageable) {
        return service.findByUsername(username, pageable);
    }
    @GetMapping("/genre/{id}")
    public Page<Song> getByGenreId(@PathVariable Long id, Pageable pageable)
    {
        return service.findByGenreId(id, pageable);
    }
    @GetMapping("/artist/{id}")
    public Page<Song> getByArtistId(@PathVariable Long id, Pageable pageable) {
        return service.findByArtistId(id, pageable);
    }
}