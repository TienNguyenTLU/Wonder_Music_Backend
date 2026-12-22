package com.ms.app.service;

import com.ms.app.dto.SongRatingDTO;
import com.ms.app.model.Song;
import com.ms.app.model.SongRating;
import com.ms.app.model.User;
import com.ms.app.repository.SongRatingRepository;
import com.ms.app.repository.SongRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class SongRatingService {
    private final SongRatingRepository ratings;
    private final SongRepository songs;

    public SongRatingService(SongRatingRepository ratings, SongRepository songs) {
        this.ratings = ratings;
        this.songs = songs;
    }

    @Transactional(readOnly = true)
    public SongRatingDTO getRating(Long songId, User user) {
        requireAvailableSong(songId);
        Double average = ratings.findAverageForSong(songId);
        long count = ratings.countBySongId(songId);
        Integer userRating = user == null ? null : ratings.findBySongIdAndUserId(songId, user.getId())
                .map(SongRating::getRating).orElse(null);
        return new SongRatingDTO(average == null ? 0.0 : Math.round(average * 100.0) / 100.0, count, userRating);
    }

    @Transactional
    public SongRatingDTO rate(Long songId, Integer rating, User user) {
        if (user == null || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to rate a song");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
        }
        Song song = requireAvailableSong(songId);
        SongRating songRating = ratings.findBySongIdAndUserId(songId, user.getId()).orElseGet(() -> {
            SongRating newRating = new SongRating();
            newRating.setSong(song);
            newRating.setUser(user);
            newRating.setCreatedAt(LocalDateTime.now());
            return newRating;
        });
        songRating.setRating(rating);
        songRating.setUpdatedAt(LocalDateTime.now());
        ratings.save(songRating);
        return getRating(songId, user);
    }

    private Song requireAvailableSong(Long songId) {
        Song song = songs.findById(songId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        if (!"ACTIVE".equalsIgnoreCase(song.getStatus()) || !song.isPublic() || song.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found");
        }
        return song;
    }
}
