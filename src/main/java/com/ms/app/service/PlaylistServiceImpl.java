package com.ms.app.service;

import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.dto.PlaylistDTO;
import com.ms.app.model.Playlist;
import com.ms.app.model.User;
import com.ms.app.repository.PlaylistRepository;
import com.ms.app.repository.PlaylistSongRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class PlaylistServiceImpl implements PlaylistService {
    private final PlaylistRepository repo;
    private final CloudinaryService cloudinaryService;
    private final PlaylistSongRepository playlistSongRepo;
    public PlaylistServiceImpl(PlaylistRepository repo, CloudinaryService cloudinaryService, PlaylistSongRepository playlistSongRepo) {
        this.repo = repo;
        this.cloudinaryService = cloudinaryService;
        this.playlistSongRepo = playlistSongRepo;
    }
    @Override
    public Playlist create(PlaylistDTO playlist, MultipartFile coverFile, MultipartFile wallpaperFile, User user) {
        requireAuthenticated(user);
        Playlist play = new Playlist();
        play.setUser(user);
        play.setName(playlist.getName());
        play.setCreatedAt(LocalDateTime.now());
        play.setDescription(playlist.getDescription());
        if (coverFile != null && !coverFile.isEmpty()) {
            play.setCoverUrl(uploadPlaylistImage(coverFile, user.getId(), false));
        }
        if (wallpaperFile != null && !wallpaperFile.isEmpty()) {
            play.setWallpaperUrl(uploadPlaylistImage(wallpaperFile, user.getId(), true));
        }
        play.setIsPublic(playlist.getIsPublic());
        return repo.save(play);
    }
    @Override
    public Playlist update(Long id, PlaylistDTO playlist, MultipartFile coverFile, MultipartFile wallpaperFile, User requester) {
        Playlist old = findPlaylist(id);
        requireOwnerOrAdmin(old, requester);
        old.setName(playlist.getName());
        old.setDescription(playlist.getDescription() == null || playlist.getDescription().isBlank()
                ? null : playlist.getDescription().trim());
        Long userId = old.getUser().getId();
        if (coverFile != null && !coverFile.isEmpty()) {
            old.setCoverUrl(uploadPlaylistImage(coverFile, userId, false));
        }
        if (wallpaperFile != null && !wallpaperFile.isEmpty()) {
            old.setWallpaperUrl(uploadPlaylistImage(wallpaperFile, userId, true));
        }
        old.setIsPublic(playlist.getIsPublic());
        return repo.save(old);
    }

    private String uploadPlaylistImage(MultipartFile file, Long userId, boolean wallpaper) {
        try {
            Map data = cloudinaryService.uploadUserPlaylistImage(file, userId, wallpaper);
            Object secureUrl = data.get("secure_url");
            if (secureUrl instanceof String url && !url.isBlank()) return url;
            throw new IllegalStateException("Cloudinary did not return a secure playlist image URL");
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Playlist image could not be uploaded", exception);
        }
    }
    @Override
    public void delete(Long id, User requester) throws IOException {
        Playlist play = findPlaylist(id);
        requireOwnerOrAdmin(play, requester);
        String coverUrl = play.getCoverUrl();
        String wallpaperUrl = play.getWallpaperUrl();
        cloudinaryService.deleteImage(cloudinaryService.extractPublicID(coverUrl));
        if (wallpaperUrl != null) {
            cloudinaryService.deleteWallpaper(cloudinaryService.extractPublicID(wallpaperUrl));
        }
        repo.deleteById(id);
    }
    @Override
    @Transactional(readOnly = true)
    public Page<Playlist> findAll(Pageable pageable) {
        return repo.findByIsPublicTrue(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Playlist findById(Long id, User requester) {
        Playlist playlist = findPlaylist(id);
        if (!isPublic(playlist) && !isOwnerOrAdmin(playlist, requester)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found");
        }
        return playlist;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Playlist> findByUserId(User requester, Pageable pageable) {
        requireAuthenticated(requester);
        return repo.findByUserId(requester.getId(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PlayListSongResponse> getSongsInPlaylist(Long playlistId, User requester, Pageable pageable) {
        Playlist playlist = findPlaylist(playlistId);
        if (!isPublic(playlist) && !isOwnerOrAdmin(playlist, requester)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found");
        }
        return playlistSongRepo.findByPlaylistId(playlistId, pageable).map(PlayListSongResponse::fromEntity);
    }

    private Playlist findPlaylist(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Playlist not found"));
    }

    private void requireAuthenticated(User requester) {
        if (requester == null || requester.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to access playlists");
        }
    }

    private void requireOwnerOrAdmin(Playlist playlist, User requester) {
        requireAuthenticated(requester);
        if (!isOwnerOrAdmin(playlist, requester)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this playlist");
        }
    }

    private boolean isOwnerOrAdmin(Playlist playlist, User requester) {
        User owner = playlist.getUser();
        return requester != null && requester.getId() != null
                && ((owner != null && requester.getId().equals(owner.getId())) || isAdmin());
    }

    private boolean isPublic(Playlist playlist) {
        return Boolean.TRUE.equals(playlist.getIsPublic());
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
