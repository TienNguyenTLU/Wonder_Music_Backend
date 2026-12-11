package com.ms.app.repository;

import com.ms.app.model.ThemeColor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeColorRepository extends JpaRepository<ThemeColor, Long> {
    boolean existsByNameIgnoreCase(String name);
    java.util.Optional<ThemeColor> findByColorKey(String colorKey);
    java.util.List<ThemeColor> findByColorKeyIsNotNullOrderByColorKeyAsc();
}
