package com.mannshanti.group71.dto.request;

import com.mannshanti.group71.model.Emotion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public  class VideoAnalysisDto {
    private String transcript;
    private Emotion detectedMood;
    private List<String> secondaryMoods;
    private String aiInsight;
    private String wisdomQuote;
    private String wisdomSource;



}

