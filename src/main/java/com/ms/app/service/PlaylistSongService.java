package com.ms.app.service;
import com.ms.app.dto.PlaylistSongDTO;
import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PlaylistSongService {
    PlayListSongResponse addSong(PlaylistSongDTO ps, User requester);
    void removeSong(Long playlistId, Long songId, User requester);
    Page<PlayListSongResponse> findByPlaylist(Long id, User requester, Pageable pageable);
    void deleteById(Long id, User requester);
}
