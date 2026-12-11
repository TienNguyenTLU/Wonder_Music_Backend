package com.ms.app.repository;

import com.ms.app.model.AdminBanner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminBannerRepository extends JpaRepository<AdminBanner, Long> {
    List<AdminBanner> findByStatusOrderByCreatedAtDesc(String status);
}
