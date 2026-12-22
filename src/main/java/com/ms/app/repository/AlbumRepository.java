package com.ms.app.repository;

import com.ms.app.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlbumRepository extends JpaRepository<Album, Long> {
    List<Album> findByArtistIdOrderByReleaseDateDescCreatedAtDesc(Long artistId);
    List<Album> findByArtistIdAndStatusAndIsPublicTrueOrderByReleaseDateDescReleasedAtDesc(Long artistId, String status);
}
