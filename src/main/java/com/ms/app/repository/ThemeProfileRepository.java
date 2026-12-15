package com.ms.app.repository;

import com.ms.app.model.ThemeProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ThemeProfileRepository extends JpaRepository<ThemeProfile, Long> {
    boolean existsByNameIgnoreCase(String name);
    Optional<ThemeProfile> findByIsDefaultTrue();
    Page<ThemeProfile> findAllByOrderByIsDefaultDescCreatedAtDesc(Pageable pageable);
}
