package com.ms.app.controller;

import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.dto.PlaylistDTO;
import com.ms.app.dto.RatedPlaylistDTO;
import com.ms.app.dto.SongRatingDTO;
import com.ms.app.model.Playlist;
import com.ms.app.model.User;
import com.ms.app.service.CollectionRatingService;
import com.ms.app.service.PlaylistService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;

import java.io.IOException;

@RestController
@RequestMapping("/api/playlists")
public class PlaylistController {

    private final PlaylistService service;
    private final CollectionRatingService ratings;

    public PlaylistController(PlaylistService service, CollectionRatingService ratings) {
        this.service = service;
        this.ratings = ratings;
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
                           @Valid @RequestBody PlaylistDTO playlist) {
        return service.update(id, playlist, null, null, requester);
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
    public Page<RatedPlaylistDTO> all(@PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(pageable).map(this::toRatedDTO);
    }

    @GetMapping("/{id}/rating")
    public SongRatingDTO getRating(@PathVariable Long id, @AuthenticationPrincipal User requester) {
        return ratings.getPlaylistRating(id, requester);
    }

    @PutMapping("/{id}/rating")
    public SongRatingDTO rate(@PathVariable Long id, @RequestBody RatingRequest request,
                              @AuthenticationPrincipal User requester) {
        return ratings.ratePlaylist(id, request.rating(), requester);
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

    private RatedPlaylistDTO toRatedDTO(Playlist playlist) {
        RatedPlaylistDTO dto = new RatedPlaylistDTO();
        dto.setId(playlist.getId());
        dto.setName(playlist.getName());
        dto.setDescription(playlist.getDescription());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setWallpaperUrl(playlist.getWallpaperUrl());
        dto.setIsPublic(playlist.getIsPublic());
        dto.setCreatedAt(playlist.getCreatedAt());
        dto.setUserId(playlist.getUser() == null ? null : playlist.getUser().getId());
        dto.setAverageRating(ratings.playlistAverage(playlist.getId()));
        dto.setRatingCount(ratings.playlistCount(playlist.getId()));
        return dto;
    }

    public record RatingRequest(Integer rating) {}
}
