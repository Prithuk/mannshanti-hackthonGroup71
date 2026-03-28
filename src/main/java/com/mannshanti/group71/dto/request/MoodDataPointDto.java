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
public class MoodDataPointDto {
    private LocalDateTime timestamp;
    private Emotion emotion;
    private Integer intensity;
}
