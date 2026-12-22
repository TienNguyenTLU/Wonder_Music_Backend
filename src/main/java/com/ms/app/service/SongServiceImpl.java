package com.ms.app.service;

import com.ms.app.dto.SongUploadDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.Genre;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.GenreRepository;
import com.ms.app.repository.SongRepository;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SongServiceImpl implements SongService {
    private static final long MAX_AUDIO_SIZE_BYTES = 100L * 1024 * 1024;
    private static final long MAX_COVER_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> COVER_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final SongRepository songRepo;
    private final CloudinaryService cloudinaryService;
    private final ArtistRepository artistRepo;
    private final GenreRepository genreRepo;

    public SongServiceImpl(SongRepository songRepo,
                           CloudinaryService cloudinaryService,
                           ArtistRepository artistRepo,
                           GenreRepository genreRepo) {
        this.songRepo = songRepo;
        this.cloudinaryService = cloudinaryService;
        this.artistRepo = artistRepo;
        this.genreRepo = genreRepo;
    }

    @Override
    @Transactional
    public Song create(SongUploadDTO dto, MultipartFile audioFile, MultipartFile imageFile, User uploader) {
        validateAudio(audioFile);
        validateCover(imageFile);
        if (uploader == null || uploader.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to upload music");
        }

        Song song = new Song();
        song.setUser(uploader);
        song.setTitle(dto.getTitle().trim());
        song.setDescription(blankToNull(dto.getDescription()));
        song.setStatus("PENDING");
        song.setPublic(Boolean.TRUE.equals(dto.getIsPublic()));
        song.setCreatedAt(LocalDateTime.now());
        song.setReleaseDate(dto.getReleaseDate() == null ? LocalDate.now() : dto.getReleaseDate());
        song.setUpdatedAt(LocalDateTime.now());
        song.setDuration(0);

        if (dto.getArtistId() != null) {
            Artist artist = artistRepo.findById(dto.getArtistId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Artist not found"));
            if (!uploader.getId().equals(artist.getUserId()) && !isAdmin()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only upload under your own artist profile");
            }
            song.setArtist(artist);
        } else {
            artistRepo.findFirstByUserIdOrderByIdAsc(uploader.getId()).ifPresent(song::setArtist);
        }

        Genre genre = genreRepo.findById(dto.getGenreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Genre not found"));
        song.setGenre(genre);
        song = songRepo.saveAndFlush(song);

        Map<?, ?> audioResult = null;
        Map<?, ?> coverResult = null;
        try {
            audioResult = cloudinaryService.uploadUserAudio(audioFile, uploader.getId(), song.getId(), song.isPublic());
            coverResult = cloudinaryService.uploadUserCover(imageFile, uploader.getId(), song.getId(), song.isPublic());
            Object duration = audioResult.get("duration");
            if (!(duration instanceof Number number)) {
                throw new IllegalStateException("Cloudinary did not return the audio duration");
            }
            song.setFileUrl(requiredUploadValue(audioResult, "secure_url", "audio URL"));
            song.setCoverUrl(requiredUploadValue(coverResult, "secure_url", "cover URL"));
            song.setAudioPublicId(requiredUploadValue(audioResult, "public_id", "audio public ID"));
            song.setCoverPublicId(requiredUploadValue(coverResult, "public_id", "cover public ID"));
            song.setDuration(number.intValue());
            song.setUpdatedAt(LocalDateTime.now());
            return songRepo.save(song);
        } catch (IOException exception) {
            cleanupRemoteUpload(audioResult, "video", song.isPublic(), exception);
            cleanupRemoteUpload(coverResult, "image", song.isPublic(), exception);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Music could not be uploaded to Cloudinary", exception);
        } catch (RuntimeException exception) {
            cleanupRemoteUpload(audioResult, "video", song.isPublic(), exception);
            cleanupRemoteUpload(coverResult, "image", song.isPublic(), exception);
            throw exception;
        }
    }

    @Override
    @Transactional
    public void delete(Long id, User requester) throws IOException {
        Song song = songRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        if (requester == null || (!isAdmin() && !requester.getId().equals(song.getUser().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this song");
        }
        try {
            String storedAudioPublicId = song.getAudioPublicId();
            String audioPublicId = storedAudioPublicId;
            if (audioPublicId == null || audioPublicId.isBlank()) audioPublicId = cloudinaryService.extractPublicID(song.getFileUrl());
            if (!audioPublicId.isBlank()) {
                if (storedAudioPublicId == null || storedAudioPublicId.isBlank()) cloudinaryService.deleteFile(audioPublicId);
                else cloudinaryService.deleteUserAudio(audioPublicId, song.isPublic());
            }
            String storedCoverPublicId = song.getCoverPublicId();
            String coverPublicId = storedCoverPublicId;
            if (coverPublicId == null || coverPublicId.isBlank()) coverPublicId = cloudinaryService.extractPublicID(song.getCoverUrl());
            if (!coverPublicId.isBlank()) {
                if (storedCoverPublicId == null || storedCoverPublicId.isBlank()) cloudinaryService.deleteImage(coverPublicId);
                else cloudinaryService.deleteUserCover(coverPublicId, song.isPublic());
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Song media could not be removed from Cloudinary", exception);
        }
        songRepo.delete(song);
    }

    @Override
    @Transactional(readOnly = true)
    public Song findById(Long id) {
        Song song = songRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        if (isPubliclyAvailable(song) || isOwnerOrAdmin(song)) return song;
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found");
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Song> findByUserId(Long userId, Pageable pageable) {
        requireOwnerOrAdmin(userId);
        return songRepo.findByUserIdAndDeletedAtIsNull(userId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Song> findByUsername(String username, Pageable pageable) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || (!isAdmin() && !(authentication.getPrincipal() instanceof User user
                && user.getUsername().equalsIgnoreCase(username)))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own uploads");
        }
        return songRepo.findByUserUsernameAndDeletedAtIsNull(username, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Song> findAll(String query, Pageable pageable) {
        String normalizedQuery = query == null ? "" : query.trim();
        Page<Song> page = normalizedQuery.isEmpty()
                ? songRepo.findPublicOrderedByReleaseDate(pageable)
                : songRepo.findPublicMatching(normalizedQuery, pageable);
        page.getContent().forEach(song -> {
            song.getArtist();
            song.getGenre();
        });
        return page;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Song> findByGenreId(Long id, Pageable pageable) {
        return songRepo.findPublicByGenreId(id, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Song> findByArtistId(Long id, Pageable pageable) {
        return songRepo.findPublicByArtistId(id, pageable);
    }

    private void requireOwnerOrAdmin(Long userId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || (!isAdmin() && !(authentication.getPrincipal() instanceof User user
                && user.getId().equals(userId)))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own uploads");
        }
    }

    private boolean isOwnerOrAdmin(Song song) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return isAdmin() || (authentication != null && authentication.getPrincipal() instanceof User user
                && song.getUser() != null && user.getId().equals(song.getUser().getId()));
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private boolean isPubliclyAvailable(Song song) {
        return "ACTIVE".equalsIgnoreCase(song.getStatus()) && song.isPublic() && song.getDeletedAt() == null;
    }

    private void validateAudio(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an MP3 audio file");
        }
        if (file.getSize() > MAX_AUDIO_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Audio must be 100 MB or smaller");
        }
        String contentType = normalizedContentType(file);
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!Set.of("", "audio/mpeg", "audio/mp3", "application/octet-stream").contains(contentType)
                || !filename.endsWith(".mp3")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only MP3 audio files are supported");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(3);
            boolean id3 = header.length == 3 && header[0] == 'I' && header[1] == 'D' && header[2] == '3';
            boolean frameSync = header.length >= 2 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xE0) == 0xE0;
            if (!id3 && !frameSync) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file content is not a valid MP3");
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The audio file could not be read", exception);
        }
    }

    private void validateCover(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a cover image");
        }
        if (file.getSize() > MAX_COVER_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Cover must be 10 MB or smaller");
        }
        String contentType = normalizedContentType(file);
        if (!COVER_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cover must be JPEG, PNG or WebP");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            boolean valid = switch (contentType) {
                case "image/jpeg" -> header.length >= 3 && (header[0] & 0xFF) == 0xFF
                        && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "image/png" -> header.length >= 8 && (header[0] & 0xFF) == 0x89
                        && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                        && header[4] == 0x0D && header[5] == 0x0A
                        && header[6] == 0x1A && header[7] == 0x0A;
                case "image/webp" -> header.length >= 12
                        && new String(header, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                        && new String(header, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
                default -> false;
            };
            if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The cover content is not a valid image");
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The cover image could not be read", exception);
        }
    }

    private String normalizedContentType(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType == null ? "" : contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private String requiredUploadValue(Map<?, ?> result, String key, String label) {
        Object value = result.get(key);
        if (value instanceof String text && !text.isBlank()) return text;
        throw new IllegalStateException("Cloudinary did not return the " + label);
    }

    private void cleanupRemoteUpload(Map<?, ?> result, String resourceType, boolean isPublic, Exception original) {
        if (result == null || !(result.get("public_id") instanceof String publicId) || publicId.isBlank()) return;
        try {
            if ("image".equals(resourceType)) cloudinaryService.deleteUserCover(publicId, isPublic);
            else cloudinaryService.deleteUserAudio(publicId, isPublic);
        } catch (IOException cleanupError) {
            original.addSuppressed(cleanupError);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
