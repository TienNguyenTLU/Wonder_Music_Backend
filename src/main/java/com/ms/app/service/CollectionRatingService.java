package com.ms.app.service;

import com.ms.app.dto.SongRatingDTO;
import com.ms.app.model.*;
import com.ms.app.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class CollectionRatingService {
    private final AlbumRatingRepository albumRatings;
    private final PlaylistRatingRepository playlistRatings;
    private final AlbumRepository albums;
    private final PlaylistRepository playlists;

    public CollectionRatingService(AlbumRatingRepository albumRatings, PlaylistRatingRepository playlistRatings,
                                   AlbumRepository albums, PlaylistRepository playlists) {
        this.albumRatings = albumRatings;
        this.playlistRatings = playlistRatings;
        this.albums = albums;
        this.playlists = playlists;
    }

    @Transactional(readOnly = true)
    public SongRatingDTO getAlbumRating(Long albumId, User user) {
        Album album = albums.findById(albumId)
                .filter(item -> "PUBLISHED".equals(item.getStatus()) && item.isPublic())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found"));
        Double average = albumRatings.findAverageForAlbum(album.getId());
        Integer mine = user == null ? null : albumRatings.findByAlbumIdAndUserId(albumId, user.getId())
                .map(AlbumRating::getRating).orElse(null);
        return new SongRatingDTO(rounded(average), albumRatings.countByAlbumId(albumId), mine);
    }

    @Transactional
    public SongRatingDTO rateAlbum(Long albumId, Integer rating, User user) {
        requireUserAndRating(user, rating);
        Album album = albums.findById(albumId)
                .filter(item -> "PUBLISHED".equals(item.getStatus()) && item.isPublic())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found"));
        AlbumRating item = albumRatings.findByAlbumIdAndUserId(albumId, user.getId()).orElseGet(() -> {
            AlbumRating created = new AlbumRating();
            created.setAlbum(album);
            created.setUser(user);
            created.setCreatedAt(LocalDateTime.now());
            return created;
        });
        item.setRating(rating);
        item.setUpdatedAt(LocalDateTime.now());
        albumRatings.save(item);
        return getAlbumRating(albumId, user);
    }

    @Transactional(readOnly = true)
    public SongRatingDTO getPlaylistRating(Long playlistId, User user) {
        Playlist playlist = playlists.findById(playlistId)
                .filter(item -> Boolean.TRUE.equals(item.getIsPublic()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found"));
        Double average = playlistRatings.findAverageForPlaylist(playlist.getId());
        Integer mine = user == null ? null : playlistRatings.findByPlaylistIdAndUserId(playlistId, user.getId())
                .map(PlaylistRating::getRating).orElse(null);
        return new SongRatingDTO(rounded(average), playlistRatings.countByPlaylistId(playlistId), mine);
    }

    @Transactional
    public SongRatingDTO ratePlaylist(Long playlistId, Integer rating, User user) {
        requireUserAndRating(user, rating);
        Playlist playlist = playlists.findById(playlistId)
                .filter(item -> Boolean.TRUE.equals(item.getIsPublic()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found"));
        PlaylistRating item = playlistRatings.findByPlaylistIdAndUserId(playlistId, user.getId()).orElseGet(() -> {
            PlaylistRating created = new PlaylistRating();
            created.setPlaylist(playlist);
            created.setUser(user);
            created.setCreatedAt(LocalDateTime.now());
            return created;
        });
        item.setRating(rating);
        item.setUpdatedAt(LocalDateTime.now());
        playlistRatings.save(item);
        return getPlaylistRating(playlistId, user);
    }

    public double albumAverage(Long id) { return rounded(albumRatings.findAverageForAlbum(id)); }
    public long albumCount(Long id) { return albumRatings.countByAlbumId(id); }
    public double playlistAverage(Long id) { return rounded(playlistRatings.findAverageForPlaylist(id)); }
    public long playlistCount(Long id) { return playlistRatings.countByPlaylistId(id); }

    private void requireUserAndRating(User user, Integer rating) {
        if (user == null || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to rate this collection");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
        }
    }

    private double rounded(Double value) {
        return value == null ? 0.0 : Math.round(value * 100.0) / 100.0;
    }
}
