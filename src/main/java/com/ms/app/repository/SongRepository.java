package com.ms.app.repository;

import com.ms.app.model.Song;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.util.List;

public interface SongRepository extends JpaRepository<Song, Long> {

    List<Song> findByUserId(Long userId);

    @Query("select distinct s from Song s join s.songArtists sa where sa.artist.id = :artistId")
    List<Song> findByArtistId(@Param("artistId") Long artistId);

    @Query("select distinct s from Song s join s.songGenres sg where sg.genre.id = :genreId")
    List<Song> findByGenreId(@Param("genreId") Long genreId);

    List<Song> findByStatus(String status);
    List<Song> findByUserUsername(String username);

    List<Song> findByStatusAndIsPublicTrueAndDeletedAtIsNull(String status);

    List<Song> findByUserUsernameAndDeletedAtIsNull(String username);

    List<Song> findByUserIdAndDeletedAtIsNull(Long userId);

    @Query("select distinct s from Song s join s.songArtists sa where sa.artist.id = :artistId and s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null")
    List<Song> findPublicByArtistId(@Param("artistId") Long artistId);

    @Query("select distinct s from Song s join s.songGenres sg where sg.genre.id = :genreId and s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null")
    List<Song> findPublicByGenreId(@Param("genreId") Long genreId);

    Page<Song> findByStatusAndDeletedAtIsNull(String status, Pageable pageable);

    Page<Song> findByDeletedAtIsNull(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Song s where s.id = :id and s.deletedAt is null")
    Optional<Song> findByIdForUpdate(@Param("id") Long id);
}
