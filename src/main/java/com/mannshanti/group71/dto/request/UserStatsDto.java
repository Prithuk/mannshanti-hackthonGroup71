package com.mannshanti.group71.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public  class UserStatsDto {
    private String sessionId;
    private String name;
    private Integer currentStreak;
    private Integer longestStreak;
    private Integer totalCheckins;
    private Long totalCapsules;
    private List<MoodDataPointDto> moodHistory;
    private Map<String, Long> emotionFrequency;
    private LocalDateTime memberSince;
}
