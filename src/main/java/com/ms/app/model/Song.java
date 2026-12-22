package com.ms.app.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
@Entity
@Table(name = "songs")
@Getter
@Setter
public class Song {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @Column(columnDefinition = "text")
    private String description;
    @Column(name = "file_url", length = 500)
    private String fileUrl;
    @Column(name = "audio_public_id", length = 1000)
    @JsonIgnore
    private String audioPublicId;
    @Column(name = "cover_url", length = 500)
    private String coverUrl;
    @Column(name = "cover_public_id", length = 1000)
    @JsonIgnore
    private String coverPublicId;
    private Integer duration;
    private String status;
    @Column(name = "is_public", nullable = false)
    @JsonProperty("isPublic")
    private boolean isPublic = true;
    @Column(name = "moderation_reason", length = 40)
    private String moderationReason;
    @Column(name = "moderation_note", columnDefinition = "text")
    private String moderationNote;
    @Column(name = "moderated_at")
    private LocalDateTime moderatedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by")
    @JsonIgnore
    private User moderatedBy;
    private LocalDateTime createdAt;
    @Column(name = "release_date")
    private LocalDate releaseDate;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    @ManyToOne
    @JoinColumn(name = "uploader_user_id")
    private User user;
    @OneToMany(mappedBy = "song", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @JsonIgnore
    private List<SongArtist> songArtists = new ArrayList<>();
    @OneToMany(mappedBy = "song", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @JsonIgnore
    private List<SongGenre> songGenres = new ArrayList<>();

    @Transient
    public Artist getArtist() {
        return songArtists.isEmpty() ? null : songArtists.get(0).getArtist();
    }

    @Transient
    public void setArtist(Artist artist) {
        songArtists.clear();
        if (artist != null) {
            SongArtist songArtist = new SongArtist();
            songArtist.setSong(this);
            songArtist.setArtist(artist);
            songArtist.setRole("PRIMARY");
            songArtist.setOrderIndex(0);
            songArtists.add(songArtist);
        }
    }

    @Transient
    public Genre getGenre() {
        return songGenres.isEmpty() ? null : songGenres.get(0).getGenre();
    }

    @Transient
    public void setGenre(Genre genre) {
        songGenres.clear();
        if (genre != null) {
            SongGenre songGenre = new SongGenre();
            songGenre.setSong(this);
            songGenre.setGenre(genre);
            songGenres.add(songGenre);
        }
    }
}
