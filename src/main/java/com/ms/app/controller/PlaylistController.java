package com.ms.app.controller;

import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.dto.PlaylistDTO;
import com.ms.app.model.Playlist;
import com.ms.app.model.User;
import com.ms.app.service.PlaylistService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/playlists")
public class PlaylistController {

    private final PlaylistService service;

    public PlaylistController(PlaylistService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Playlist> create(@AuthenticationPrincipal User owner,
                            @RequestPart("playlist") PlaylistDTO playlist,
                            @RequestPart("cover") MultipartFile coverFile,
                            @RequestPart(value = "wallpaper", required = false) MultipartFile wallpaperFile)  {
        return ResponseEntity.ok(service.create(playlist, coverFile, wallpaperFile, owner));
    }
    @PutMapping("/{id}")
    public Playlist update(@PathVariable Long id, @AuthenticationPrincipal User requester,
                           @RequestBody PlaylistDTO playlist, MultipartFile coverFile, MultipartFile wallpaperFile) {
        return service.update(id, playlist, coverFile, wallpaperFile, requester);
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
    public Page<Playlist> all(@PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    public Playlist get(@PathVariable Long id, @AuthenticationPrincipal User requester) {
        return service.findById(id, requester);
    }
    @GetMapping("/me")
    public Page<Playlist> getByUser(@AuthenticationPrincipal User requester,
                                    @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findByUserId(requester, pageable);
    }
    @GetMapping("/{id}/songs")
    public Page<PlayListSongResponse> getSongsByPlaylist(
            @PathVariable Long id,
            @AuthenticationPrincipal User requester,
            @PageableDefault(sort = "position") Pageable pageable) {
        return service.getSongsInPlaylist(id, requester, pageable);
    }
}
