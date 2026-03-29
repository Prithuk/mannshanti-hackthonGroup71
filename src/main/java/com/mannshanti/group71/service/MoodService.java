package com.mannshanti.group71.service;

import com.mannshanti.group71.dto.request.AiGuidanceDto;
import com.mannshanti.group71.dto.request.MoodDataPointDto;
import com.mannshanti.group71.dto.request.UserStatsDto;
import com.mannshanti.group71.dto.response.MoodCheckinResponseDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.MoodEntry;
import com.mannshanti.group71.model.User;
import com.mannshanti.group71.repository.MoodEntryRepository;
import com.mannshanti.group71.repository.TimeCapsuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MoodService {

    private final MoodEntryRepository moodEntryRepository;
    private final TimeCapsuleRepository timeCapsuleRepository;
    private final GeminiAiService aiService;
    private final UserService userService;

    @Transactional
    public MoodCheckinResponseDto checkin(String sessionId, Emotion emotion,
                                          String note, Integer intensityLevel) {
        User user = userService.getUser(sessionId);
        AiGuidanceDto guidance = aiService.getGuidance(emotion, note);

        MoodEntry entry = MoodEntry.builder()
                .user(user).emotion(emotion).note(note)
                .aiGuidance(guidance.getGuidance())
                .wisdomQuote(guidance.getWisdomQuote())
                .wisdomSource(guidance.getWisdomSource())
                .intensityLevel(intensityLevel != null ? intensityLevel : 3)
                .build();

        entry = moodEntryRepository.save(entry);
        user = userService.updateStreak(user);

        return MoodCheckinResponseDto.builder()
                .entryId(entry.getId()).emotion(emotion)
                .aiGuidance(guidance.getGuidance())
                .wisdomQuote(guidance.getWisdomQuote())
                .wisdomSource(guidance.getWisdomSource())
                .currentStreak(user.getCurrentStreak())
                .checkinTime(entry.getCreatedAt())
                .build();
    }

    public List<MoodDataPointDto> getMoodHistory(String sessionId) {
        User user = userService.getUser(sessionId);
        return moodEntryRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(e -> MoodDataPointDto.builder()
                        .timestamp(e.getCreatedAt())
                        .emotion(e.getEmotion())
                        .intensity(e.getIntensityLevel())
                        .build())
                .collect(Collectors.toList());
    }

    public UserStatsDto getUserStats(String sessionId) {
        User user = userService.getUser(sessionId);
        long capsules = timeCapsuleRepository.countByUser(user);
        List<MoodDataPointDto> history = getMoodHistory(sessionId);

        List<Object[]> freq = moodEntryRepository.findEmotionFrequencyByUser(user);
        Map<String, Long> emotionFreq = new LinkedHashMap<>();
        for (Object[] row : freq) {
            emotionFreq.put(row[0].toString(), (Long) row[1]);
        }

        return UserStatsDto.builder()
                .sessionId(user.getSessionId()).name(user.getName())
                .currentStreak(user.getCurrentStreak())
                .longestStreak(user.getLongestStreak())
                .totalCheckins(user.getTotalCheckins())
                .totalCapsules(capsules)
                .moodHistory(history)
                .emotionFrequency(emotionFreq)
                .memberSince(user.getCreatedAt())
                .build();
    }
}

