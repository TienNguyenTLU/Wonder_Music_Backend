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

    Page<Song> findByUserId(Long userId, Pageable pageable);

    @Query("select distinct s from Song s join s.songArtists sa where sa.artist.id = :artistId")
    Page<Song> findByArtistId(@Param("artistId") Long artistId, Pageable pageable);

    @Query("select distinct s from Song s join s.songGenres sg where sg.genre.id = :genreId")
    Page<Song> findByGenreId(@Param("genreId") Long genreId, Pageable pageable);

    List<Song> findByStatus(String status);
    List<Song> findByUserUsername(String username);

    Page<Song> findByStatusAndIsPublicTrueAndDeletedAtIsNull(String status, Pageable pageable);

    @Query("select s from Song s where s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null " +
            "order by s.releaseDate desc nulls last, s.createdAt desc")
    Page<Song> findPublicOrderedByReleaseDate(Pageable pageable);

    @Query("""
            select distinct s from Song s
            left join s.songArtists sa
            left join sa.artist artist
            where s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null
              and (:query = '' or lower(s.title) like lower(concat('%', :query, '%'))
                   or lower(artist.name) like lower(concat('%', :query, '%')))
            order by s.releaseDate desc nulls last, s.createdAt desc
            """)
    Page<Song> findPublicMatching(@Param("query") String query, Pageable pageable);

    Page<Song> findByUserUsernameAndDeletedAtIsNull(String username, Pageable pageable);

    Page<Song> findByUserIdAndDeletedAtIsNull(Long userId, Pageable pageable);

    @Query("select distinct s from Song s join s.songArtists sa where sa.artist.id = :artistId and s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null order by s.releaseDate desc nulls last, s.createdAt desc")
    Page<Song> findPublicByArtistId(@Param("artistId") Long artistId, Pageable pageable);

    @Query("select distinct s from Song s join s.songGenres sg where sg.genre.id = :genreId and s.status = 'ACTIVE' and s.isPublic = true and s.deletedAt is null order by s.releaseDate desc nulls last, s.createdAt desc")
    Page<Song> findPublicByGenreId(@Param("genreId") Long genreId, Pageable pageable);

    Page<Song> findByStatusAndDeletedAtIsNull(String status, Pageable pageable);

    Page<Song> findByDeletedAtIsNull(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Song s where s.id = :id and s.deletedAt is null")
    Optional<Song> findByIdForUpdate(@Param("id") Long id);
}
