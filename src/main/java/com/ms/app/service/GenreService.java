package com.ms.app.service;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GenreService {
    Genre create(GenreDTO genre);
    Genre update(Long id, GenreDTO genre);
    void delete(Long id);
    Page<Genre> findAll(Pageable pageable);
    Genre findById(Long id);
}