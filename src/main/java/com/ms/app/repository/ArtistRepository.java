package com.ms.app.repository;
import com.ms.app.model.Artist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArtistRepository extends JpaRepository<Artist, Long> {
    Optional<Artist> findFirstByUserIdOrderByIdAsc(Long userId);
    List<Artist> findByIdIn(List<Long> ids);
}
