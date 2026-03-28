package com.mannshanti.group71.service;

import com.mannshanti.group71.dto.request.TimeCapsuleDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.TimeCapsule;
import com.mannshanti.group71.model.User;
import com.mannshanti.group71.repository.TimeCapsuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CapsuleService {

    private final TimeCapsuleRepository capsuleRepository;
    private final UserService userService;

    @Transactional
    public TimeCapsuleDto createCapsule(String sessionId, Emotion emotion, String message,
                                        String mediaType, String mediaData) {
        User user = userService.getUser(sessionId);

        TimeCapsule capsule = TimeCapsule.builder()
                .user(user)
                .emotionAtCapture(emotion)
                .message(message)
                .mediaType(mediaType != null ? mediaType : "text")
                .mediaData(mediaData)
                .timesResurfaced(0)
                .build();

        capsule = capsuleRepository.save(capsule);
        return toDto(capsule);
    }

    public List<TimeCapsuleDto> getUserCapsules(String sessionId) {
        User user = userService.getUser(sessionId);
        return capsuleRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public List<TimeCapsuleDto> getCapsulesByEmotion(String sessionId, Emotion emotion) {
        User user = userService.getUser(sessionId);
        return capsuleRepository.findByUserAndEmotionAtCaptureOrderByCreatedAtDesc(user, emotion)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public TimeCapsuleDto getRandomCapsule(String sessionId) {
        User user = userService.getUser(sessionId);
        return capsuleRepository.findRandomByUser(user)
                .map(this::toDto)
                .orElse(null);
    }

    private TimeCapsuleDto toDto(TimeCapsule c) {
        return TimeCapsuleDto.builder()
                .id(c.getId())
                .emotionAtCapture(c.getEmotionAtCapture())
                .message(c.getMessage())
                .mediaType(c.getMediaType())
                .mediaData(c.getMediaData())
                .createdAt(c.getCreatedAt())
                .timesResurfaced(c.getTimesResurfaced())
                .timeAgo(getTimeAgo(c.getCreatedAt()))
                .build();
    }

    private String getTimeAgo(LocalDateTime dateTime) {
        long days = ChronoUnit.DAYS.between(dateTime, LocalDateTime.now());
        if (days == 0) return "today";
        if (days == 1) return "yesterday";
        if (days < 7) return days + " days ago";
        if (days < 30) return (days / 7) + " weeks ago";
        if (days < 365) return (days / 30) + " months ago";
        return (days / 365) + " years ago";
    }
}