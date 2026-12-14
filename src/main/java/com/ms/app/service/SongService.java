package com.ms.app.service;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface SongService {
    Song create(SongUploadDTO song, MultipartFile mp3File, MultipartFile imageFile, User uploader) throws IOException;
    void delete(Long id, User requester) throws IOException;
    Page<Song> findAll(String query, Pageable pageable);
    Song findById(Long id);
    Page<Song> findByUserId(Long userId, Pageable pageable);
    Page<Song> findByUsername(String username, Pageable pageable);
    Page<Song> findByGenreId(Long id, Pageable pageable);
    Page<Song> findByArtistId(Long id, Pageable pageable);
}
