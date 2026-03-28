package com.mannshanti.group71.repository;


import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.TimeCapsule;
import com.mannshanti.group71.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TimeCapsuleRepository extends JpaRepository<TimeCapsule, Long> {

    List<TimeCapsule> findByUserOrderByCreatedAtDesc(User user);

    List<TimeCapsule> findByUserAndEmotionAtCaptureOrderByCreatedAtDesc(User user, Emotion emotion);

    @Query("SELECT t FROM TimeCapsule t WHERE t.user = :user AND t.emotionAtCapture = :emotion ORDER BY t.createdAt ASC")
    List<TimeCapsule> findOldestByUserAndEmotion(User user, Emotion emotion);

    long countByUser(User user);

    @Query("SELECT t FROM TimeCapsule t WHERE t.user = :user ORDER BY RAND() LIMIT 1")
    Optional<TimeCapsule> findRandomByUser(User user);
}
