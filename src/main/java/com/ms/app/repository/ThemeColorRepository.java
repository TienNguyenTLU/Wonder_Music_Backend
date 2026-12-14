package com.ms.app.repository;

import com.ms.app.model.ThemeColor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeColorRepository extends JpaRepository<ThemeColor, Long> {
    boolean existsByNameIgnoreCase(String name);
    java.util.Optional<ThemeColor> findByColorKey(String colorKey);
    Page<ThemeColor> findByColorKeyIsNotNullOrderByColorKeyAsc(Pageable pageable);
}
