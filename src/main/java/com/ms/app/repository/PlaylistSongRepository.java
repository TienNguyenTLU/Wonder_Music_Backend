package com.ms.app.repository;
import com.ms.app.model.PlaylistSong;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface PlaylistSongRepository extends JpaRepository<PlaylistSong, Long> {
    Page<PlaylistSong> findByPlaylistId(Long playlistId, Pageable pageable);
    Optional<PlaylistSong> findFirstByPlaylistIdOrderByPositionDesc(Long playlistId);
    Optional<PlaylistSong> findByIdAndPlaylist_User_Id(Long id, Long userId);
    void deleteByPlaylistIdAndSongId(Long playlistId, Long songId);

}
