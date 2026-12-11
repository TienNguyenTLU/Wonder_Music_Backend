package com.ms.app.controller;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.service.SongService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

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
    public List<Song> all() {
        return service.findAll();
    }
    @GetMapping("/{id}")
    public Song get(@PathVariable Long id) {
        return service.findById(id);
    }
    @GetMapping("/user_id/{userId}")
    public List<Song> getByUserId(@PathVariable Long userId) {
        return service.findByUserId(userId);
    }
    @GetMapping("/user/{username}")
    public List<Song> getByUsername(@PathVariable String username) {
        return service.findByUsername(username);
    }
    @GetMapping("/genre/{id}")
    public List<Song> getByGenreId(@PathVariable Long id)
    {
        return service.findByGenreId(id);
    }
    @GetMapping("/artist/{id}")
    public List<Song> getByArtistId(@PathVariable Long id) {
        return service.findByArtistId(id);
    }
}