package com.ms.app.repository;

import com.ms.app.model.SongRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SongRatingRepository extends JpaRepository<SongRating, Long> {
    @Query("select avg(r.rating) from SongRating r where r.song.id = :songId")
    Double findAverageForSong(@Param("songId") Long songId);

    long countBySongId(Long songId);

    Optional<SongRating> findBySongIdAndUserId(Long songId, Long userId);
}
