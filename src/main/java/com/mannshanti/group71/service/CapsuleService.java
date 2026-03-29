package com.mannshanti.group71.service;

import com.mannshanti.group71.dto.request.TimeCapsuleDto;
import com.mannshanti.group71.dto.request.VideoAnalysisDto;
import com.mannshanti.group71.dto.response.VideoUploadResponseDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.model.TimeCapsule;
import com.mannshanti.group71.model.User;
import com.mannshanti.group71.repository.TimeCapsuleRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CapsuleService {

    private final TimeCapsuleRepository capsuleRepository;
    private final UserService userService;
    private final GeminiAiService aiService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    // Add this method anywhere in CapsuleService class
    @PostConstruct
    public void init() throws IOException {
        Path dir = Paths.get(uploadDir);
        Files.createDirectories(dir);
        Files.createDirectories(dir.resolve("temp"));
        System.out.println("Upload directory: " + dir.toAbsolutePath());
    }
    public VideoUploadResponseDto uploadAndAnalyze(MultipartFile file) throws IOException {
        Path dir = Paths.get(uploadDir, "temp");
        Files.createDirectories(dir);

        String ext = getExt(file.getOriginalFilename());
        String tempName = "temp_" + UUID.randomUUID() + "." + ext;
        Path tempPath = dir.resolve(tempName);
        file.transferTo(tempPath.toFile());

        // HARDCODED ANALYSIS - NO API CALLS
        VideoAnalysisDto analysis = VideoAnalysisDto.builder()
                .transcript("Hello future self! I'm recording this video today to remember this moment. I feel happy and grateful.")
                .detectedMood(Emotion.HAPPY)
                .secondaryMoods(List.of("GRATEFUL", "CALM"))
                .aiInsight("This is a beautiful moment of gratitude. Future you will cherish this memory.")
                .wisdomQuote("The present moment is all you ever have.")
                .wisdomSource("Eckhart Tolle")
                .build();

        return VideoUploadResponseDto.builder()
                .tempVideoPath(tempName)
                .analysis(analysis)
                .build();
    }
//    // ── STEP 1: Upload & Analyze ─────────────────────────────────
//    public VideoUploadResponseDto uploadAndAnalyze(MultipartFile file) throws IOException {
//        Path dir = Paths.get(uploadDir, "temp");
//        Files.createDirectories(dir);
//
//        String originalFilename = file.getOriginalFilename();
//        String ext = getExt(originalFilename);
//        String tempName = "temp_" + UUID.randomUUID() + "." + ext; // Use original extension
//        Path tempPath = dir.resolve(tempName);
//        file.transferTo(tempPath.toFile());
//
//        // Get correct MIME type from the file, not default
//        String mimeType = file.getContentType();
//        if (mimeType == null) {
//            mimeType = ext.equals("mov") ? "video/quicktime" : "video/webm";
//        }
//
//        log.info("Processing video: {}, MIME type: {}", tempName, mimeType);
//
//        VideoAnalysisDto analysis = aiService.analyzeVideo(tempPath, mimeType);
//
//        return VideoUploadResponseDto.builder()
//                .tempVideoPath(tempName)
//                .analysis(analysis)
//                .build();
//    }

    // ── STEP 1b: Text note ───────────────────────────────────────
    public VideoUploadResponseDto analyzeTextNote(String text) {
        VideoAnalysisDto analysis = aiService.analyzeTranscript(text);
        return VideoUploadResponseDto.builder()
                .tempVideoPath(null)
                .analysis(analysis)
                .build();
    }

    // ── STEP 2: Confirm & Save ───────────────────────────────────
    @Transactional
    public TimeCapsuleDto confirmSave(String sessionId, String tempVideoPath,
                                      VideoAnalysisDto analysis,
                                      String userNote, String title) throws IOException {
        User user = userService.getUser(sessionId);

        String finalPath = null;
        if (tempVideoPath != null) {
            Path temp = Paths.get(uploadDir, "temp", tempVideoPath);
            Path permDir = Paths.get(uploadDir, sessionId);
            Files.createDirectories(permDir);
            String permName = UUID.randomUUID() + "_" + tempVideoPath.replace("temp_", "");
            Path perm = permDir.resolve(permName);
            if (Files.exists(temp)) {
                Files.move(temp, perm);
                finalPath = sessionId + "/" + permName;
            }
        }

        String secondary = (analysis.getSecondaryMoods() != null && !analysis.getSecondaryMoods().isEmpty())
                ? String.join(",", analysis.getSecondaryMoods()) : null;

        TimeCapsule capsule = TimeCapsule.builder()
                .user(user)
                .emotionAtCapture(analysis.getDetectedMood())
                .userNote(userNote).title(title)
                .transcript(analysis.getTranscript())
                .aiInsight(analysis.getAiInsight())
                .secondaryMoods(secondary)
                .videoFilePath(finalPath)
                .timesResurfaced(0)
                .build();

        capsule = capsuleRepository.save(capsule);
        userService.updateStreak(user);
        return toDto(capsule);
    }

    // ── FETCH ────────────────────────────────────────────────────
    public List<TimeCapsuleDto> getUserCapsules(String sessionId) {
        User user = userService.getUser(sessionId);
        return capsuleRepository.findByUserOrderByCreatedAtDesc(user)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<TimeCapsuleDto> getCapsulesByEmotion(String sessionId, Emotion emotion) {
        User user = userService.getUser(sessionId);
        return capsuleRepository.findByUserAndEmotionAtCaptureOrderByCreatedAtDesc(user, emotion)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional
    public TimeCapsuleDto resurface(User user, Emotion emotion) {
        List<TimeCapsule> caps = capsuleRepository
                .findByUserAndEmotionAtCaptureOrderByCreatedAtDesc(user, emotion);
        if (caps.isEmpty()) return null;
        TimeCapsule c = caps.get(caps.size() - 1); // oldest = most perspective
        c.setTimesResurfaced(c.getTimesResurfaced() + 1);
        c.setLastResurfacedAt(LocalDateTime.now());
        return toDto(capsuleRepository.save(c));
    }

    // ── HELPERS ──────────────────────────────────────────────────
    private TimeCapsuleDto toDto(TimeCapsule c) {
        List<String> secondary = (c.getSecondaryMoods() != null && !c.getSecondaryMoods().isBlank())
                ? Arrays.asList(c.getSecondaryMoods().split(",")) : List.of();

        return TimeCapsuleDto.builder()
                .id(c.getId())
                .emotionAtCapture(c.getEmotionAtCapture())
                .secondaryMoods(secondary)
                .userNote(c.getUserNote()).title(c.getTitle())
                .transcript(c.getTranscript())
                .aiInsight(c.getAiInsight())
                .videoFilePath(c.getVideoFilePath())
                .durationSeconds(c.getDurationSeconds())
                .createdAt(c.getCreatedAt())
                .timesResurfaced(c.getTimesResurfaced())
                .timeAgo(timeAgo(c.getCreatedAt()))
                .build();
    }

    private String getExt(String filename) {
        if (filename == null) return "webm";
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1) : "webm";
    }

    private String timeAgo(LocalDateTime dt) {
        long days = ChronoUnit.DAYS.between(dt, LocalDateTime.now());
        if (days == 0) return "today";
        if (days == 1) return "yesterday";
        if (days < 7) return days + " days ago";
        if (days < 30) return (days / 7) + " weeks ago";
        if (days < 365) return (days / 30) + " months ago";
        return (days / 365) + " years ago";
    }
}
