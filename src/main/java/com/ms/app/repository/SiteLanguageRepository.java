package com.ms.app.repository;

import com.ms.app.model.SiteLanguage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteLanguageRepository extends JpaRepository<SiteLanguage, String> {
}
