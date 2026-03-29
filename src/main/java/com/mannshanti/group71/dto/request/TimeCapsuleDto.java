package com.mannshanti.group71.dto.request;

import com.mannshanti.group71.model.Emotion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimeCapsuleDto {
    private Long id;
    private Emotion emotionAtCapture;
    private List<String> secondaryMoods;
    private String userNote;
    private String title;
    private String transcript;
    private String aiInsight;
    private String wisdomQuote;
    private String wisdomSource;
    private String videoFilePath;
    private Integer durationSeconds;
    private LocalDateTime createdAt;
    private Integer timesResurfaced;
    private String timeAgo;
}
