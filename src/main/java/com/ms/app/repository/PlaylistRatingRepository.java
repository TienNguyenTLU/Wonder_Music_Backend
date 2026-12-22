package com.ms.app.repository;

import com.ms.app.model.PlaylistRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PlaylistRatingRepository extends JpaRepository<PlaylistRating, Long> {
    @Query("select avg(r.rating) from PlaylistRating r where r.playlist.id = :playlistId")
    Double findAverageForPlaylist(@Param("playlistId") Long playlistId);

    long countByPlaylistId(Long playlistId);

    Optional<PlaylistRating> findByPlaylistIdAndUserId(Long playlistId, Long userId);
}
