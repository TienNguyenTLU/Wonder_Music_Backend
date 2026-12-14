package com.ms.app.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "follows")
public class Follow {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @JoinColumn(name = "follower_user_id")
        @ManyToOne
        @JsonIgnore
        private User user;
        @Column(name = "target_type", length = 40)
        private String targetType;
        @Column(name = "target_id")
        private Long targetId;
        @Transient
        private Artist artist;
}
