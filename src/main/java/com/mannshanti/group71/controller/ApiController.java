package com.mannshanti.group71.controller;

import com.mannshanti.group71.dto.request.MoodDataPointDto;
import com.mannshanti.group71.dto.request.TimeCapsuleDto;
import com.mannshanti.group71.dto.request.UserStatsDto;
import com.mannshanti.group71.dto.response.ApiResponseDto;
import com.mannshanti.group71.dto.response.MoodCheckinResponseDto;
import com.mannshanti.group71.dto.response.SessionResponseDto;
import com.mannshanti.group71.model.Emotion;
import com.mannshanti.group71.service.CapsuleService;
import com.mannshanti.group71.service.MoodService;
import com.mannshanti.group71.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    // ── Session ──────────────────────────────────────────────────

    @PostMapping("/session")
    public ResponseEntity<ApiResponseDto<SessionResponseDto>> createOrGetSession(
            @RequestBody Map<String, String> body) {
        String sessionId = body.getOrDefault("sessionId", UserService.generateSessionId());
        String name = body.get("name");
        SessionResponseDto result = userService.getOrCreateSession(sessionId, name);
        return ResponseEntity.ok(ApiResponseDto.ok("Session ready", result));
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponseDto<SessionResponseDto>> getSession(
            @PathVariable String sessionId) {
        try {
            SessionResponseDto result = userService.getOrCreateSession(sessionId, null);
            return ResponseEntity.ok(ApiResponseDto.ok(result));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponseDto.error("Session not found"));
        }
    }

    // ── Mood Check-in ─────────────────────────────────────────────

    /**
     * POST /api/mood/checkin
     * Body: { sessionId, emotion, note?, intensityLevel? }
     */
    @PostMapping("/mood/checkin")
    public ResponseEntity<ApiResponseDto<MoodCheckinResponseDto>> checkin(
            @RequestBody Map<String, Object> body) {
        String sessionId = (String) body.get("sessionId");
        Emotion emotion = Emotion.valueOf(((String) body.get("emotion")).toUpperCase());
        String note = (String) body.get("note");
        Integer intensity = body.get("intensityLevel") != null
                ? Integer.parseInt(body.get("intensityLevel").toString()) : 3;

        MoodCheckinResponseDto result = moodService.checkin(sessionId, emotion, note, intensity);
        return ResponseEntity.ok(ApiResponseDto.ok("Check-in complete", result));
    }

    /**
     * GET /api/mood/history?sessionId=xxx
     */
    @GetMapping("/mood/history")
    public ResponseEntity<ApiResponseDto<List<MoodDataPointDto>>> getMoodHistory(
            @RequestParam String sessionId) {
        List<MoodDataPointDto> history = moodService.getMoodHistory(sessionId);
        return ResponseEntity.ok(ApiResponseDto.ok(history));
    }

    /**
     * GET /api/mood/stats?sessionId=xxx
     */
    @GetMapping("/mood/stats")
    public ResponseEntity<ApiResponseDto<UserStatsDto>> getUserStats(
            @RequestParam String sessionId) {
        UserStatsDto stats = moodService.getUserStats(sessionId);
        return ResponseEntity.ok(ApiResponseDto.ok(stats));
    }

    // ── Time Capsule ──────────────────────────────────────────────

    /**
     * POST /api/capsule
     * Body: { sessionId, emotionAtCapture, message, mediaType?, mediaData? }
     */
    @PostMapping("/capsule")
    public ResponseEntity<ApiResponseDto<TimeCapsuleDto>> createCapsule(
            @RequestBody Map<String, Object> body) {
        String sessionId = (String) body.get("sessionId");
        Emotion emotion = Emotion.valueOf(((String) body.get("emotionAtCapture")).toUpperCase());
        String message = (String) body.get("message");
        String mediaType = (String) body.getOrDefault("mediaType", "text");
        String mediaData = (String) body.get("mediaData");

        TimeCapsuleDto result = capsuleService.createCapsule(sessionId, emotion, message, mediaType, mediaData);
        return ResponseEntity.ok(ApiResponseDto.ok("Capsule saved to your archive", result));
    }

    /**
     * GET /api/capsule?sessionId=xxx
     */
    @GetMapping("/capsule")
    public ResponseEntity<ApiResponseDto<List<TimeCapsuleDto>>> getCapsules(
            @RequestParam String sessionId) {
        List<TimeCapsuleDto> capsules = capsuleService.getUserCapsules(sessionId);
        return ResponseEntity.ok(ApiResponseDto.ok(capsules));
    }

    /**
     * GET /api/capsule/resurface?sessionId=xxx&emotion=ANXIOUS
     */
    @GetMapping("/capsule/resurface")
    public ResponseEntity<ApiResponseDto<List<TimeCapsuleDto>>> resurfaceCapsules(
            @RequestParam String sessionId,
            @RequestParam String emotion) {
        Emotion e = Emotion.valueOf(emotion.toUpperCase());
        List<TimeCapsuleDto> capsules = capsuleService.getCapsulesByEmotion(sessionId, e);
        return ResponseEntity.ok(ApiResponseDto.ok(capsules));
    }

    /**
     * GET /api/capsule/random?sessionId=xxx
     */
    @GetMapping("/capsule/random")
    public ResponseEntity<ApiResponseDto<TimeCapsuleDto>> randomCapsule(
            @RequestParam String sessionId) {
        TimeCapsuleDto capsule = capsuleService.getRandomCapsule(sessionId);
        return ResponseEntity.ok(ApiResponseDto.ok(capsule));
    }
}