package com.ms.app.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    @Column(length = 255)
    private String email;
    @Column(name = "display_name")
    private String displayname;
    @Column(name = "password_hash", length = 255)
    @JsonIgnore
    private String password;
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;
    @Column(name = "profile_background_url", length = 500)
    private String backgroundUrl;
    @Column(columnDefinition = "text")
    private String bio;
    @Column(name = "status", length = 32)
    private String status = "ACTIVE";
    @Column(name = "theme_profile_id")
    private Long themeProfileId;

    private LocalDateTime createdAt;
}
