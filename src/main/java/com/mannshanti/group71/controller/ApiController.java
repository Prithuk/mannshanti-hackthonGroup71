package com.mannshanti.group71.controller;

import com.mannshanti.group71.dto.request.MoodDataPointDto;
import com.mannshanti.group71.dto.request.TimeCapsuleDto;
import com.mannshanti.group71.dto.request.UserStatsDto;
import com.mannshanti.group71.dto.request.VideoAnalysisDto;
import com.mannshanti.group71.dto.response.ApiResponseDto;
import com.mannshanti.group71.dto.response.MoodCheckinResponseDto;
import com.mannshanti.group71.dto.response.SessionResponseDto;
import com.mannshanti.group71.dto.response.VideoUploadResponseDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.service.CapsuleService;
import com.mannshanti.group71.service.MoodService;
import com.mannshanti.group71.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ApiController {

    private final MoodService moodService;
    private final CapsuleService capsuleService;
    private final UserService userService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    // ── Session ──────────────────────────────────────────────────
    @PostMapping("/session")
    public ResponseEntity<ApiResponseDto<SessionResponseDto>> session(
            @RequestBody Map<String, String> body) {
        String sid = body.getOrDefault("sessionId", UserService.generateSessionId());
        return ResponseEntity.ok(ApiResponseDto.ok("Session ready",
                userService.getOrCreateSession(sid, body.get("name"))));
    }

    // ── Manual mood check-in (for breathing flow) ─────────────────
    @PostMapping("/mood/checkin")
    public ResponseEntity<ApiResponseDto<MoodCheckinResponseDto>> checkin(
            @RequestBody Map<String, Object> body) {
        String sid = (String) body.get("sessionId");
        Emotion emotion = Emotion.valueOf(((String) body.get("emotion")).toUpperCase());
        String note = (String) body.get("note");
        Integer intensity = body.get("intensityLevel") != null
                ? Integer.parseInt(body.get("intensityLevel").toString()) : 3;
        return ResponseEntity.ok(ApiResponseDto.ok("Check-in complete",
                moodService.checkin(sid, emotion, note, intensity)));
    }

    @GetMapping("/mood/stats")
    public ResponseEntity<ApiResponseDto<UserStatsDto>> stats(@RequestParam String sessionId) {
        return ResponseEntity.ok(ApiResponseDto.ok(moodService.getUserStats(sessionId)));
    }

    @GetMapping("/mood/history")
    public ResponseEntity<ApiResponseDto<List<MoodDataPointDto>>> history(
            @RequestParam String sessionId) {
        return ResponseEntity.ok(ApiResponseDto.ok(moodService.getMoodHistory(sessionId)));
    }

    // ── STEP 1: Upload video → analyze ───────────────────────────
    @PostMapping(value = "/memory/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponseDto<VideoUploadResponseDto>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sessionId") String sessionId) {
        try {
            return ResponseEntity.ok(ApiResponseDto.ok("Analyzed",
                    capsuleService.uploadAndAnalyze(file)));
        } catch (IOException e) {
            return ResponseEntity.ok(ApiResponseDto.error("Upload failed: " + e.getMessage()));
        }
    }

    // ── STEP 1b: Text note → analyze ─────────────────────────────
    @PostMapping("/memory/analyze-text")
    public ResponseEntity<ApiResponseDto<VideoUploadResponseDto>> analyzeText(
            @RequestBody Map<String, String> body) {
        String text = body.get("text");
        if (text == null || text.isBlank())
            return ResponseEntity.ok(ApiResponseDto.error("Text is empty"));
        return ResponseEntity.ok(ApiResponseDto.ok("Analyzed",
                capsuleService.analyzeTextNote(text)));
    }

    // ── STEP 2: Save confirmed memory ────────────────────────────
    @PostMapping("/memory/save")
    public ResponseEntity<ApiResponseDto<TimeCapsuleDto>> save(
            @RequestBody Map<String, Object> body) {
        try {
            String sid = (String) body.get("sessionId");
            String tempPath = (String) body.get("tempVideoPath");
            String note = (String) body.get("userNote");
            String title = (String) body.get("title");

            @SuppressWarnings("unchecked")
            Map<String, Object> am = (Map<String, Object>) body.get("analysis");
            VideoAnalysisDto analysis = rehydrate(am);

            return ResponseEntity.ok(ApiResponseDto.ok("Memory sealed",
                    capsuleService.confirmSave(sid, tempPath, analysis, note, title)));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponseDto.error("Save failed: " + e.getMessage()));
        }
    }

    // ── Fetch memories ────────────────────────────────────────────
    @GetMapping("/memory")
    public ResponseEntity<ApiResponseDto<List<TimeCapsuleDto>>> getMemories(
            @RequestParam String sessionId) {
        return ResponseEntity.ok(ApiResponseDto.ok(capsuleService.getUserCapsules(sessionId)));
    }

    @GetMapping("/memory/resurface")
    public ResponseEntity<ApiResponseDto<List<TimeCapsuleDto>>> resurface(
            @RequestParam String sessionId, @RequestParam String emotion) {
        return ResponseEntity.ok(ApiResponseDto.ok(
                capsuleService.getCapsulesByEmotion(sessionId, Emotion.valueOf(emotion.toUpperCase()))));
    }

    // ── Serve video files ─────────────────────────────────────────
    @GetMapping("/video/{sessionId}/{filename}")
    public ResponseEntity<Resource> video(
            @PathVariable String sessionId, @PathVariable String filename) {
        try {
            Path file = Paths.get(uploadDir, sessionId, filename);
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists()) return ResponseEntity.notFound().build();
            String ct = filename.endsWith(".mp4") ? "video/mp4" : "video/webm";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, ct)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ── Helper ────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VideoAnalysisDto rehydrate(Map<String, Object> m) {
        if (m == null) return VideoAnalysisDto.builder()
                .detectedMood(Emotion.CALM).transcript("").aiInsight("").build();
        Emotion mood;
        try { mood = Emotion.valueOf(((String) m.get("detectedMood")).toUpperCase()); }
        catch (Exception e) { mood = Emotion.CALM; }
        return VideoAnalysisDto.builder()
                .transcript((String) m.getOrDefault("transcript", ""))
                .detectedMood(mood)
                .secondaryMoods((List<String>) m.getOrDefault("secondaryMoods", List.of()))
                .aiInsight((String) m.getOrDefault("aiInsight", ""))
                .wisdomQuote((String) m.getOrDefault("wisdomQuote", ""))
                .wisdomSource((String) m.getOrDefault("wisdomSource", ""))
                .build();
    }
}
