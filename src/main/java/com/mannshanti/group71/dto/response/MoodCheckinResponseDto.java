package com.mannshanti.group71.dto.response;

import com.mannshanti.group71.dto.request.TimeCapsuleDto;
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
public  class MoodCheckinResponseDto {
    private Long entryId;
    private Emotion emotion;
    private String aiGuidance;
    private String wisdomQuote;
    private String wisdomSource;
    private TimeCapsuleDto resurfacedCapsule; // past self message, if any
    private Integer currentStreak;
    private LocalDateTime checkinTime;
}
