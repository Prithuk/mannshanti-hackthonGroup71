package com.mannshanti.group71.dto.request;

import com.mannshanti.group71.model.Emotion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimeCapsuleDto {
    private Long id;
    private Emotion emotionAtCapture;
    private String message;
    private String mediaType;
    private String mediaData;
    private LocalDateTime createdAt;
    private Integer timesResurfaced;
    private String timeAgo; // "3 days ago", "2 weeks ago"
}
