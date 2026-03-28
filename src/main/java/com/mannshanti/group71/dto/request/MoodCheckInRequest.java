package com.mannshanti.group71.dto.request;

import com.mannshanti.group71.model.Emotion;
import lombok.Data;

@Data
public class MoodCheckInRequest {

    private String sessionId;
    private Emotion emotion;
    private String note;
    private Integer intensityLevel; // 1-5

}
