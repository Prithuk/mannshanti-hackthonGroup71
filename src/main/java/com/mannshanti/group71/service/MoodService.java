package com.mannshanti.group71.service;

import com.mannshanti.group71.dto.request.AiGuidanceDto;
import com.mannshanti.group71.dto.request.MoodDataPointDto;
import com.mannshanti.group71.dto.request.TimeCapsuleDto;
import com.mannshanti.group71.dto.request.UserStatsDto;
import com.mannshanti.group71.dto.response.MoodCheckinResponseDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.MoodEntry;
import com.mannshanti.group71.model.TimeCapsule;
import com.mannshanti.group71.model.User;
import com.mannshanti.group71.repository.MoodEntryRepository;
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
public class MoodService {
    private final MoodEntryRepository moodEntryRepository;
    private final TimeCapsuleRepository timeCapsuleRepository;
    private final ClaudeAiService claudeAiService;
    private final UserService userService;

    @Transactional
    public MoodCheckinResponseDto checkin(String sessionId, Emotion emotion, String note, Integer intensityLevel) {
        User user = userService.getUser(sessionId);

        // Get AI guidance
        AiGuidanceDto guidance = claudeAiService.getGuidance(emotion, note);

        // Save mood entry
        MoodEntry entry = MoodEntry.builder()
                .user(user)
                .emotion(emotion)
                .note(note)
                .aiGuidance(guidance.getGuidance())
                .wisdomQuote(guidance.getWisdomQuote())
                .wisdomSource(guidance.getWisdomSource())
                .intensityLevel(intensityLevel != null ? intensityLevel : 3)
                .build();

        entry = moodEntryRepository.save(entry);

        // Update streak
        user = userService.updateStreak(user);

        // Try to resurface a past capsule for this emotion
        TimeCapsuleDto resurfaced = findResurfaceCapsule(user, emotion);

        return MoodCheckinResponseDto.builder()
                .entryId(entry.getId())
                .emotion(emotion)
                .aiGuidance(guidance.getGuidance())
                .wisdomQuote(guidance.getWisdomQuote())
                .wisdomSource(guidance.getWisdomSource())
                .resurfacedCapsule(resurfaced)
                .currentStreak(user.getCurrentStreak())
                .checkinTime(entry.getCreatedAt())
                .build();
    }

    private TimeCapsuleDto findResurfaceCapsule(User user, Emotion emotion) {
        List<TimeCapsule> capsules = timeCapsuleRepository
                .findByUserAndEmotionAtCaptureOrderByCreatedAtDesc(user, emotion);

        if (capsules.isEmpty()) return null;

        // Find oldest relevant one (most likely to give fresh perspective)
        TimeCapsule capsule = capsules.get(capsules.size() - 1);

        // Update resurface count
        capsule.setTimesResurfaced(capsule.getTimesResurfaced() + 1);
        capsule.setLastResurfacedAt(LocalDateTime.now());
        timeCapsuleRepository.save(capsule);

        return toDto(capsule);
    }

    public List<MoodDataPointDto> getMoodHistory(String sessionId) {
        User user = userService.getUser(sessionId);
        List<MoodEntry> entries = moodEntryRepository.findByUserOrderByCreatedAtDesc(user);

        return entries.stream()
                .map(e -> MoodDataPointDto.builder()
                        .timestamp(e.getCreatedAt())
                        .emotion(e.getEmotion())
                        .intensity(e.getIntensityLevel())
                        .build())
                .collect(Collectors.toList());
    }

    public UserStatsDto getUserStats(String sessionId) {
        User user = userService.getUser(sessionId);

        List<MoodDataPointDto> history = getMoodHistory(sessionId);
        long capsuleCount = timeCapsuleRepository.countByUser(user);

        List<Object[]> freq = moodEntryRepository.findEmotionFrequencyByUser(user);
        java.util.Map<String, Long> emotionFreq = new java.util.LinkedHashMap<>();
        for (Object[] row : freq) {
            emotionFreq.put(row[0].toString(), (Long) row[1]);
        }

        return UserStatsDto.builder()
                .sessionId(user.getSessionId())
                .name(user.getName())
                .currentStreak(user.getCurrentStreak())
                .longestStreak(user.getLongestStreak())
                .totalCheckins(user.getTotalCheckins())
                .totalCapsules(capsuleCount)
                .moodHistory(history)
                .emotionFrequency(emotionFreq)
                .memberSince(user.getCreatedAt())
                .build();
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
