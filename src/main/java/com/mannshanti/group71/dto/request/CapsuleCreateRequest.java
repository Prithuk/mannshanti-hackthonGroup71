package com.mannshanti.group71.dto.request;

import com.mannshanti.group71.model.Emotion;
import lombok.Data;


@Data
public class CapsuleCreateRequest {

    private String sessionId;
    private Emotion emotionAtCapture;
    private String message;
    private String mediaType; // "text", "audio", "video"
    private String mediaData;

}
