package com.mannshanti.group71.repository;


import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.MoodEntry;
import com.mannshanti.group71.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MoodEntryRepository extends JpaRepository<MoodEntry, Long> {

    List<MoodEntry> findByUserOrderByCreatedAtDesc(User user);

    List<MoodEntry> findByUserAndCreatedAtAfterOrderByCreatedAtDesc(User user, LocalDateTime after);

    List<MoodEntry> findByUserAndEmotionOrderByCreatedAtDesc(User user, Emotion emotion);

    @Query("SELECT m.emotion, COUNT(m) FROM MoodEntry m WHERE m.user = :user GROUP BY m.emotion ORDER BY COUNT(m) DESC")
    List<Object[]> findEmotionFrequencyByUser(User user);

    long countByUser(User user);
}