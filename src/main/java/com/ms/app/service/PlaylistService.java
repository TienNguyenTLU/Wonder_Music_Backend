package com.ms.app.service;

import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.dto.PlaylistDTO;
import com.ms.app.model.Playlist;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface PlaylistService {
    Playlist create(PlaylistDTO playlist, MultipartFile coverFile, MultipartFile wallpaperFile, User owner);
    Playlist update(Long id, PlaylistDTO playlist, MultipartFile coverFile, MultipartFile wallpaperFile, User requester);
    void delete(Long id, User requester) throws IOException;
    Page<Playlist> findAll(Pageable pageable);
    Playlist findById(Long id, User requester);
    Page<Playlist> findByUserId(User requester, Pageable pageable);
    Page<PlayListSongResponse> getSongsInPlaylist(Long playlistId, User requester, Pageable pageable);
}
