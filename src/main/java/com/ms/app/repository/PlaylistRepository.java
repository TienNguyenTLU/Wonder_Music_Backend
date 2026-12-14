package com.ms.app.repository;

import com.ms.app.model.Playlist;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {
    Page<Playlist> findByIsPublicTrue(Pageable pageable);
    Page<Playlist> findByUserId(Long userId, Pageable pageable);
}
