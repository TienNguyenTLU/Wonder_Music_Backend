package com.ms.app.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "admin_banners")
@Getter
@Setter
public class AdminBanner {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 120)
    private String eyebrow;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "button_label", length = 80)
    private String buttonLabel;

    @Column(nullable = false, length = 80)
    private String placement;

    @Column(name = "target_url", length = 500)
    private String targetUrl;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "image_fit", nullable = false, length = 20)
    private String imageFit = "cover";

    @Column(name = "image_position", nullable = false, length = 20)
    private String imagePosition = "center";

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();
}
