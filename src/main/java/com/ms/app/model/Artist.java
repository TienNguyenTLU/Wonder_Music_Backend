package com.ms.app.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "artists")
@Getter
@Setter
public class Artist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(columnDefinition = "text")
    private String bio;
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "is_verified")
    private Boolean isVerified = false;
    private LocalDateTime createdAt;
}

