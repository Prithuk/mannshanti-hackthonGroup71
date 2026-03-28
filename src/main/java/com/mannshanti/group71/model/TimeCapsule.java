package com.mannshanti.group71.model;


import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Table(name = "time_capsules")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeCapsule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Emotion emotionAtCapture;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    // "text", "audio", "video"
    private String mediaType;

    // base64 or URL for audio/video
    @Column(columnDefinition = "TEXT")
    private String mediaData;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Builder.Default
    private Integer timesResurfaced = 0;

    private LocalDateTime lastResurfacedAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
