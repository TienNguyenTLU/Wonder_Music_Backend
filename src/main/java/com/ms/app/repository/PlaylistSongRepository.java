package com.ms.app.repository;
import com.ms.app.model.PlaylistSong;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlaylistSongRepository extends JpaRepository<PlaylistSong, Long> {
    List<PlaylistSong> findByPlaylistId(Long playlistId);
    Optional<PlaylistSong> findFirstByPlaylistIdOrderByPositionDesc(Long playlistId);
    void deleteByPlaylistIdAndSongId(Long playlistId, Long songId);

}
