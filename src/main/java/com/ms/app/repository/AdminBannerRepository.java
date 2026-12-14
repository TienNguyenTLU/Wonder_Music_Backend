package com.ms.app.repository;

import com.ms.app.model.AdminBanner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminBannerRepository extends JpaRepository<AdminBanner, Long> {
    Page<AdminBanner> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
}
