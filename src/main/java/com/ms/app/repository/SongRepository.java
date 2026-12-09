package com.ms.app.repository;

import com.ms.app.model.Song;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface SongRepository extends JpaRepository<Song, Long> {

    List<Song> findByUserId(Long userId);

    @Query("select distinct s from Song s join s.songArtists sa where sa.artist.id = :artistId")
    List<Song> findByArtistId(@Param("artistId") Long artistId);

    @Query("select distinct s from Song s join s.songGenres sg where sg.genre.id = :genreId")
    List<Song> findByGenreId(@Param("genreId") Long genreId);

    List<Song> findByStatus(String status);
    List<Song> findByUserUsername(String username);
}
