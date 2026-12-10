package com.ms.app.repository;

import com.ms.app.model.ArtistRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArtistRequestRepository extends JpaRepository<ArtistRequest, Long> {
    Page<ArtistRequest> findByStatus(String status, Pageable pageable);

    boolean existsByUser_IdAndStatus(Long userId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from ArtistRequest request where request.id = :id")
    java.util.Optional<ArtistRequest> findByIdForUpdate(@Param("id") Long id);
}
