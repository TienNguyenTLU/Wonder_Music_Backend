package com.ms.app.controller;

import com.ms.app.dto.AlbumDTO;
import com.ms.app.model.User;
import com.ms.app.service.AlbumService;
import com.ms.app.dto.SongRatingDTO;
import com.ms.app.service.CollectionRatingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class AlbumController {
    private final AlbumService albums;
    private final CollectionRatingService ratings;

    public AlbumController(AlbumService albums, CollectionRatingService ratings) {
        this.albums = albums;
        this.ratings = ratings;
    }

    @GetMapping("/api/albums")
    public List<AlbumDTO> publicAlbums() {
        return albums.findPublicAlbums();
    }

    @GetMapping("/api/albums/{albumId}/rating")
    public SongRatingDTO getRating(@PathVariable Long albumId, @AuthenticationPrincipal User requester) {
        return ratings.getAlbumRating(albumId, requester);
    }

    @PutMapping("/api/albums/{albumId}/rating")
    public SongRatingDTO rate(@PathVariable Long albumId, @RequestBody RatingRequest request,
                              @AuthenticationPrincipal User requester) {
        return ratings.rateAlbum(albumId, request.rating(), requester);
    }

    @GetMapping("/api/artists/{artistId}/albums")
    public List<AlbumDTO> artistAlbums(@PathVariable Long artistId, @AuthenticationPrincipal User requester) {
        return albums.findForArtist(artistId, requester);
    }

    @PostMapping("/api/artists/{artistId}/albums")
    public AlbumDTO create(@PathVariable Long artistId, @Valid @RequestBody AlbumDTO request,
                           @AuthenticationPrincipal User requester) {
        return albums.create(artistId, request, requester);
    }

    @PutMapping("/api/albums/{albumId}")
    public AlbumDTO update(@PathVariable Long albumId, @Valid @RequestBody AlbumDTO request,
                           @AuthenticationPrincipal User requester) {
        return albums.update(albumId, request, requester);
    }

    @PostMapping("/api/albums/{albumId}/release")
    public AlbumDTO release(@PathVariable Long albumId, @RequestBody Map<String, Boolean> body,
                            @AuthenticationPrincipal User requester) {
        return albums.release(albumId, body == null ? null : body.get("isPublic"), requester);
    }

    @PatchMapping("/api/albums/{albumId}/privacy")
    public AlbumDTO makePrivate(@PathVariable Long albumId, @AuthenticationPrincipal User requester) {
        return albums.makePrivate(albumId, requester);
    }

    @DeleteMapping("/api/albums/{albumId}")
    public void delete(@PathVariable Long albumId, @AuthenticationPrincipal User requester) {
        albums.delete(albumId, requester);
    }

    public record RatingRequest(Integer rating) {}
}
