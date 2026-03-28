package com.mannshanti.group71.service;

import com.mannshanti.group71.dto.response.SessionResponseDto;
import com.mannshanti.group71.model.User;
import com.mannshanti.group71.repository.TimeCapsuleRepository;
import com.mannshanti.group71.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final TimeCapsuleRepository timeCapsuleRepository;

    @Transactional
    public SessionResponseDto getOrCreateSession(String sessionId, String name) {
        boolean isNew = false;

        User user = userRepository.findBySessionId(sessionId).orElse(null);

        if (user == null) {
            isNew = true;
            user = User.builder()
                    .sessionId(sessionId)
                    .name(name != null ? name : "Friend")
                    .currentStreak(0)
                    .longestStreak(0)
                    .totalCheckins(0)
                    .build();
            user = userRepository.save(user);
        } else if (name != null && !name.isBlank()) {
            user.setName(name);
            user = userRepository.save(user);
        }

        long capsules = timeCapsuleRepository.countByUser(user);

        return SessionResponseDto.builder()
                .sessionId(user.getSessionId())
                .name(user.getName())
                .currentStreak(user.getCurrentStreak())
                .totalCheckins(user.getTotalCheckins())
                .totalCapsules(capsules)
                .isNewUser(isNew)
                .build();
    }

    public static String generateSessionId() {
        return UUID.randomUUID().toString();
    }

    @Transactional
    public User updateStreak(User user) {
        LocalDate today = LocalDate.now();
        LocalDate lastDate = user.getLastStreakDate();

        if (lastDate == null) {
            // First ever check-in
            user.setCurrentStreak(1);
            user.setLastStreakDate(today);
        } else if (lastDate.equals(today)) {
            // Already checked in today — no streak change
        } else if (lastDate.equals(today.minusDays(1))) {
            // Consecutive day
            user.setCurrentStreak(user.getCurrentStreak() + 1);
            user.setLastStreakDate(today);
        } else {
            // Streak broken
            user.setCurrentStreak(1);
            user.setLastStreakDate(today);
        }

        if (user.getCurrentStreak() > user.getLongestStreak()) {
            user.setLongestStreak(user.getCurrentStreak());
        }

        user.setTotalCheckins(user.getTotalCheckins() + 1);
        user.setLastCheckinAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    public User getUser(String sessionId) {
        return userRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new RuntimeException("User not found for session: " + sessionId));
    }
}
