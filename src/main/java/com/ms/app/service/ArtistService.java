package com.ms.app.service;

import com.ms.app.dto.ArtistDTO;
import com.ms.app.model.Artist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ArtistService {
    Artist create(ArtistDTO artist);
    Artist update(Long id, ArtistDTO artist);
    void delete(Long id);
    Page<Artist> findAll(Pageable pageable);
    Artist findById(Long id);
}
