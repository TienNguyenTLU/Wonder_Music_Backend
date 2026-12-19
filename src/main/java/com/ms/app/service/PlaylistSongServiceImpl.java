package com.ms.app.service;
import com.ms.app.dto.PlaylistSongDTO;
import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.model.Playlist;
import com.ms.app.model.PlaylistSong;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.PlaylistRepository;
import com.ms.app.repository.PlaylistSongRepository;
import com.ms.app.repository.SongRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
public class PlaylistSongServiceImpl implements PlaylistSongService {
    private final PlaylistSongRepository repo;
    private final PlaylistRepository playlistRepo;
    private final SongRepository songRepo;
    public PlaylistSongServiceImpl(PlaylistSongRepository repo,
                                   PlaylistRepository playlistRepo,
                                   SongRepository songRepo) {
        this.repo = repo;
        this.playlistRepo = playlistRepo;
        this.songRepo = songRepo;
    }

    @Override
    @Transactional
    public PlayListSongResponse addSong(PlaylistSongDTO ps, User requester) {
        PlaylistSong playlistSong = new PlaylistSong();
        playlistSong.setAddedAt(LocalDateTime.now());
        Playlist playlist = findPlaylist(ps.getPlaylistId());
        requireOwnerOrAdmin(playlist, requester);
        playlistSong.setPlaylist(playlist);
        Song song = songRepo.findById(ps.getSongId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        playlistSong.setSong(song);
        playlistSong.setPosition(repo.findFirstByPlaylistIdOrderByPositionDesc(playlist.getId())
                .map(item -> item.getPosition() + 1)
                .orElse(0));
        return PlayListSongResponse.fromEntity(repo.save(playlistSong));
    }

    @Override
    public void removeSong(Long playlistId, Long songId, User requester) {
        requireOwnerOrAdmin(findPlaylist(playlistId), requester);
        repo.deleteByPlaylistIdAndSongId(playlistId, songId);
    }
    @Override
    public void deleteById(Long id, User requester) {
        PlaylistSong item = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist song not found"));
        requireOwnerOrAdmin(item.getPlaylist(), requester);
        repo.delete(item);
    }
    @Override
    @Transactional(readOnly = true)
    public Page<PlayListSongResponse> findByPlaylist(Long id, User requester, Pageable pageable) {
        Playlist playlist = findPlaylist(id);
        if (!Boolean.TRUE.equals(playlist.getIsPublic()) && !isOwnerOrAdmin(playlist, requester)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found");
        }
        return repo.findByPlaylistId(id, pageable).map(PlayListSongResponse::fromEntity);
    }

    private Playlist findPlaylist(Long id) {
        return playlistRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found"));
    }

    private void requireOwnerOrAdmin(Playlist playlist, User requester) {
        if (!isOwnerOrAdmin(playlist, requester)) {
            throw new ResponseStatusException(requester == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN,
                    "You cannot modify this playlist");
        }
    }

    private boolean isOwnerOrAdmin(Playlist playlist, User requester) {
        User owner = playlist.getUser();
        return requester != null && requester.getId() != null
                && ((owner != null && requester.getId().equals(owner.getId())) || isAdmin());
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
