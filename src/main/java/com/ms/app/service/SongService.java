package com.ms.app.service;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface SongService {
    Song create(SongUploadDTO song, MultipartFile mp3File, MultipartFile imageFile, User uploader) throws IOException;
    void delete(Long id, User requester) throws IOException;
    List<Song> findAll();
    Song findById(Long id);
    List<Song> findByUserId(Long userId);
    List<Song> findByUsername(String username);
    List<Song> findByGenreId (Long id);
    List<Song> findByArtistId(Long id);
}
