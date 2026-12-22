package com.ms.app.repository;

import com.ms.app.model.AlbumRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AlbumRatingRepository extends JpaRepository<AlbumRating, Long> {
    @Query("select avg(r.rating) from AlbumRating r where r.album.id = :albumId")
    Double findAverageForAlbum(@Param("albumId") Long albumId);

    long countByAlbumId(Long albumId);

    Optional<AlbumRating> findByAlbumIdAndUserId(Long albumId, Long userId);
}
