package com.ms.app.service;

import com.ms.app.dto.AlbumDTO;
import com.ms.app.model.Album;
import com.ms.app.model.Artist;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.AlbumRepository;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.SongRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Service
public class AlbumService {
    private final AlbumRepository albums;
    private final ArtistRepository artists;
    private final SongRepository songs;
    private final CollectionRatingService ratingService;

    public AlbumService(AlbumRepository albums, ArtistRepository artists, SongRepository songs,
                        CollectionRatingService ratingService) {
        this.albums = albums;
        this.artists = artists;
        this.songs = songs;
        this.ratingService = ratingService;
    }

    @Transactional(readOnly = true)
    public List<AlbumDTO> findPublicAlbums() {
        return albums.findAll().stream()
                .filter(album -> "PUBLISHED".equals(album.getStatus()) && album.isPublic())
                .map(this::toDTO)
                .sorted(java.util.Comparator.comparingDouble(AlbumDTO::getAverageRating).reversed()
                        .thenComparing(AlbumDTO::getRatingCount, java.util.Comparator.reverseOrder())
                        .thenComparing(AlbumDTO::getReleaseDate, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlbumDTO> findForArtist(Long artistId, User requester) {
        Artist artist = findArtist(artistId);
        boolean owner = isOwner(artist, requester) || isAdmin();
        List<Album> result = owner ? albums.findByArtistIdOrderByReleaseDateDescCreatedAtDesc(artistId)
                : albums.findByArtistIdAndStatusAndIsPublicTrueOrderByReleaseDateDescReleasedAtDesc(artistId, "PUBLISHED");
        return result.stream().map(this::toDTO).toList();
    }

    @Transactional
    public AlbumDTO create(Long artistId, AlbumDTO request, User requester) {
        Artist artist = findArtist(artistId);
        requireOwner(artist, requester);
        Album album = new Album();
        album.setArtist(artist);
        album.setStatus("DRAFT");
        album.setPublic(false);
        album.setCreatedAt(LocalDateTime.now());
        album.setReleaseDate(request.getReleaseDate() == null ? LocalDate.now() : request.getReleaseDate());
        album.setUpdatedAt(LocalDateTime.now());
        applyDraftChanges(album, request);
        return toDTO(albums.save(album));
    }

    @Transactional
    public AlbumDTO update(Long albumId, AlbumDTO request, User requester) {
        Album album = findAlbum(albumId);
        requireOwner(album.getArtist(), requester);
        requireDraft(album);
        applyDraftChanges(album, request);
        album.setUpdatedAt(LocalDateTime.now());
        return toDTO(albums.save(album));
    }

    @Transactional
    public AlbumDTO release(Long albumId, Boolean isPublic, User requester) {
        Album album = findAlbum(albumId);
        requireOwner(album.getArtist(), requester);
        requireDraft(album);
        if (album.getSongs().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add at least one song before releasing the album");
        }
        album.setStatus("PUBLISHED");
        album.setPublic(Boolean.TRUE.equals(isPublic));
        album.setReleasedAt(LocalDateTime.now());
        album.setUpdatedAt(LocalDateTime.now());
        return toDTO(albums.save(album));
    }

    @Transactional
    public AlbumDTO makePrivate(Long albumId, User requester) {
        Album album = findAlbum(albumId);
        requireOwner(album.getArtist(), requester);
        if (!"PUBLISHED".equals(album.getStatus()) || !album.isPublic()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only a public released album can be made private");
        }
        album.setPublic(false);
        album.setUpdatedAt(LocalDateTime.now());
        return toDTO(albums.save(album));
    }

    @Transactional
    public void delete(Long albumId, User requester) {
        Album album = findAlbum(albumId);
        requireOwner(album.getArtist(), requester);
        requireDraft(album);
        albums.delete(album);
    }

    private void applyDraftChanges(Album album, AlbumDTO request) {
        album.setTitle(request.getTitle().trim());
        album.setDescription(request.getDescription() == null || request.getDescription().isBlank() ? null : request.getDescription().trim());
        album.setCoverUrl(request.getCoverUrl() == null || request.getCoverUrl().isBlank() ? null : request.getCoverUrl().trim());
        if (request.getReleaseDate() != null) album.setReleaseDate(request.getReleaseDate());
        List<Long> ids = request.getSongIds() == null ? List.of() : request.getSongIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An album cannot contain a song more than once");
        }
        List<Song> selected = new ArrayList<>(songs.findAllById(ids));
        if (selected.size() != ids.size() || selected.stream().anyMatch(song -> song.getArtist() == null
                || !album.getArtist().getId().equals(song.getArtist().getId()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Albums can only contain songs from this artist");
        }
        album.setSongs(selected);
    }

    private AlbumDTO toDTO(Album album) {
        AlbumDTO dto = new AlbumDTO();
        dto.setId(album.getId());
        dto.setArtistId(album.getArtist().getId());
        dto.setArtistName(album.getArtist().getName());
        dto.setTitle(album.getTitle());
        dto.setDescription(album.getDescription());
        dto.setCoverUrl(album.getCoverUrl());
        dto.setStatus(album.getStatus());
        dto.setPublic(album.isPublic());
        dto.setCreatedAt(album.getCreatedAt());
        dto.setReleasedAt(album.getReleasedAt());
        dto.setReleaseDate(album.getReleaseDate());
        dto.setSongIds(album.getSongs().stream().map(Song::getId).toList());
        dto.setAverageRating(ratingService.albumAverage(album.getId()));
        dto.setRatingCount(ratingService.albumCount(album.getId()));
        return dto;
    }

    private Artist findArtist(Long id) {
        return artists.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artist not found"));
    }

    private Album findAlbum(Long id) {
        return albums.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found"));
    }

    private void requireDraft(Album album) {
        if (!"DRAFT".equals(album.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Released albums cannot be edited or deleted");
        }
    }

    private void requireOwner(Artist artist, User user) {
        if (!isOwner(artist, user) && !isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only this artist can manage the album");
        }
    }

    private boolean isOwner(Artist artist, User user) {
        return user != null && user.getId() != null && user.getId().equals(artist.getUserId());
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
