package com.mannshanti.group71.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mannshanti.group71.dto.request.AiGuidanceDto;
import com.mannshanti.group71.dto.request.VideoAnalysisDto;
import com.mannshanti.group71.model.Emotion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiAiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.model:gemini-2.0-flash}")
    private String model;

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;


//    // ── VIDEO ANALYSIS (multimodal) ──────────────────────────────
//    public VideoAnalysisDto analyzeVideo(Path videoPath, String mimeType) {
//        try {
//            byte[] videoBytes = Files.readAllBytes(videoPath);
//            String base64Video = Base64.getEncoder().encodeToString(videoBytes);
//
//            String prompt = """
//                You are MannShanti, a warm AI wellness companion. A user recorded a video message for their future self.
//                Analyze the video and respond with ONLY a valid JSON object (no markdown, no extra text):
//                {
//                  "transcript": "Full word-for-word transcript of what the person said",
//                  "detectedMood": "ONE of: ANXIOUS, SAD, STRESSED, ANGRY, OVERWHELMED, HOPELESS, GRATEFUL, HAPPY, CALM, PROUD",
//                  "secondaryMoods": ["optional", "additional", "moods"],
//                  "aiInsight": "2-3 warm sentences about what emotionally stood out. Be specific to what they actually said.",
//                  "wisdomQuote": "A short quote from Stoicism, Bhagavad Gita, Rumi, or Buddhist teachings relevant to their state",
//                  "wisdomSource": "e.g. Marcus Aurelius, Meditations"
//                }
//                """;
//
//            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
//                    + model + ":generateContent?key=" + apiKey;
//
//            Map<String, Object> requestBody = Map.of(
//                    "contents", List.of(Map.of(
//                            "parts", List.of(
//                                    Map.of("inline_data", Map.of("mime_type", mimeType, "data", base64Video)),
//                                    Map.of("text", prompt)
//                            )
//                    )),
//                    "generationConfig", Map.of("temperature", 0.5, "maxOutputTokens", 1500)
//            );
//
//            String response = webClientBuilder.build()
//                    .post().uri(url)
//                    .header("Content-Type", "application/json")
//                    .bodyValue(requestBody)
//                    .retrieve()
//                    .bodyToMono(String.class)
//                    .block();
//
//            return parseVideoAnalysis(response);
//
//        } catch (Exception e) {
//            log.error("Gemini video analysis failed", e);
//            return getFallbackAnalysis();
//        }
//    }
//
//    // ── TEXT ANALYSIS ────────────────────────────────────────────
//    public VideoAnalysisDto analyzeTranscript(String text) {
//        try {
//            String prompt = """
//                You are MannShanti. A user wrote this message for their future self: "%s"
//                Respond with ONLY a valid JSON object (no markdown):
//                {
//                  "transcript": "%s",
//                  "detectedMood": "ONE of: ANXIOUS, SAD, STRESSED, ANGRY, OVERWHELMED, HOPELESS, GRATEFUL, HAPPY, CALM, PROUD",
//                  "secondaryMoods": [],
//                  "aiInsight": "2-3 warm sentences about what emotionally stood out.",
//                  "wisdomQuote": "A short relevant quote from ancient wisdom or Hanuman Chalisa",
//                  "wisdomSource": "Source attribution"
//                }
//                """.formatted(text, text);
//
//            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
//                    + model + ":generateContent?key=" + apiKey;
//
//            Map<String, Object> requestBody = Map.of(
//                    "contents", List.of(Map.of(
//                            "parts", List.of(Map.of("text", prompt))
//                    )),
//                    "generationConfig", Map.of("temperature", 0.5, "maxOutputTokens", 1000)
//            );
//
//            String response = webClientBuilder.build()
//                    .post().uri(url)
//                    .header("Content-Type", "application/json")
//                    .bodyValue(requestBody)
//                    .retrieve()
//                    .bodyToMono(String.class)
//                    .block();
//
//            return parseVideoAnalysis(response);
//
//        } catch (Exception e) {
//            log.error("Gemini text analysis failed", e);
//            return getFallbackAnalysis();
//        }
//    }

    // ── MOOD GUIDANCE (breathing/manual check-in) ────────────────
    public AiGuidanceDto getGuidance(Emotion emotion, String userNote) {
        try {
            String noteCtx = (userNote != null && !userNote.isBlank())
                    ? "\nThey shared: \"" + userNote + "\"" : "";

            String prompt = """
                You are MannShanti. A user is feeling %s right now.%s
                Respond with ONLY valid JSON (no markdown):
                {
                  "guidance": "Warm 2-3 sentence message. Sound like a caring friend.",
                  "wisdomQuote": "Short quote from Stoicism, Bhagavad Gita, Rumi, or Buddhist teachings.",
                  "wisdomSource": "e.g. Marcus Aurelius, Meditations",
                  "breathingTechnique": "box for overwhelmed/stressed/angry, 478 for anxious/hopeless, calm for others"
                }
                """.formatted(emotion.toString().toLowerCase(), noteCtx);

            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", prompt))
                    )),
                    "generationConfig", Map.of("temperature", 0.7, "maxOutputTokens", 800)
            );

            String response = webClientBuilder.build()
                    .post().uri(url)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(response);
            String content = root.path("candidates").get(0)
                    .path("content").path("parts").get(0).path("text").asText();
            content = content.replaceAll("```json", "").replaceAll("```", "").trim();
            JsonNode p = objectMapper.readTree(content);

            return AiGuidanceDto.builder()
                    .guidance(p.path("guidance").asText())
                    .wisdomQuote(p.path("wisdomQuote").asText())
                    .wisdomSource(p.path("wisdomSource").asText())
                    .breathingTechnique(p.path("breathingTechnique").asText("calm"))
                    .build();

        } catch (Exception e) {
            log.error("Gemini guidance failed", e);
            return getFallbackGuidance(emotion);
        }
    }

    // ── PARSERS ──────────────────────────────────────────────────
    private VideoAnalysisDto parseVideoAnalysis(String response) throws Exception {
        JsonNode root = objectMapper.readTree(response);
        String content = root.path("candidates").get(0)
                .path("content").path("parts").get(0).path("text").asText();
        content = content.replaceAll("```json", "").replaceAll("```", "").trim();
        JsonNode p = objectMapper.readTree(content);

        List<String> secondary = new ArrayList<>();
        if (p.has("secondaryMoods") && p.get("secondaryMoods").isArray()) {
            p.get("secondaryMoods").forEach(n -> secondary.add(n.asText()));
        }

        Emotion mood;
        try { mood = Emotion.valueOf(p.path("detectedMood").asText("CALM").toUpperCase()); }
        catch (Exception e) { mood = Emotion.CALM; }

        return VideoAnalysisDto.builder()
                .transcript(p.path("transcript").asText())
                .detectedMood(mood)
                .secondaryMoods(secondary)
                .aiInsight(p.path("aiInsight").asText())
                .wisdomQuote(p.path("wisdomQuote").asText())
                .wisdomSource(p.path("wisdomSource").asText())
                .build();
    }

    private VideoAnalysisDto getFallbackAnalysis() {
        return VideoAnalysisDto.builder()
                .transcript("(Transcript unavailable)")
                .detectedMood(Emotion.CALM)
                .secondaryMoods(List.of())
                .aiInsight("Your message has been saved. Future you will be glad you took this moment.")
                .wisdomQuote("The present moment always will have been.")
                .wisdomSource("Stoic Philosophy")
                .build();
    }

    private AiGuidanceDto getFallbackGuidance(Emotion emotion) {
        Map<Emotion, AiGuidanceDto> f = Map.of(
                Emotion.ANXIOUS, AiGuidanceDto.builder()
                        .guidance("Anxiety is your mind trying to protect you. Right now, you are safe.")
                        .wisdomQuote("You have power over your mind, not outside events.")
                        .wisdomSource("Marcus Aurelius").breathingTechnique("478").build(),
                Emotion.STRESSED, AiGuidanceDto.builder()
                        .guidance("You are carrying a lot. Stress means you care about something important.")
                        .wisdomQuote("Do not anticipate trouble, or worry about what may never happen.")
                        .wisdomSource("Benjamin Franklin").breathingTechnique("box").build(),
                Emotion.SAD, AiGuidanceDto.builder()
                        .guidance("Sadness is not weakness. It is the cost of caring deeply.")
                        .wisdomQuote("Out of suffering have emerged the strongest souls.")
                        .wisdomSource("Khalil Gibran").breathingTechnique("calm").build(),
                Emotion.OVERWHELMED, AiGuidanceDto.builder()
                        .guidance("You do not have to solve everything right now. Just this breath.")
                        .wisdomQuote("One step at a time is all it takes to get there.")
                        .wisdomSource("Emily Dickinson").breathingTechnique("box").build(),
                Emotion.GRATEFUL, AiGuidanceDto.builder()
                        .guidance("What a beautiful thing — to pause and notice what is good.")
                        .wisdomQuote("Enough is a feast.")
                        .wisdomSource("Buddhist Proverb").breathingTechnique("calm").build(),
                Emotion.HOPELESS, AiGuidanceDto.builder()
                        .guidance("You have survived every single hard day until now. That is everything.")
                        .wisdomQuote("Even the darkest night will end and the sun will rise.")
                        .wisdomSource("Victor Hugo").breathingTechnique("478").build(),
                Emotion.HAPPY, AiGuidanceDto.builder()
                        .guidance("Hold onto this. Something in your life is working. Notice it.")
                        .wisdomQuote("The present moment always will have been.")
                        .wisdomSource("Stoic Philosophy").breathingTechnique("calm").build(),
                Emotion.PROUD, AiGuidanceDto.builder()
                        .guidance("You earned this feeling. Pride in your growth is healthy. Well done.")
                        .wisdomQuote("With realization of one's own potential, one can build a better world.")
                        .wisdomSource("Dalai Lama").breathingTechnique("calm").build(),
                Emotion.ANGRY, AiGuidanceDto.builder()
                        .guidance("Anger is information. Before acting, let us breathe and understand it.")
                        .wisdomQuote("Speak when you are angry and you will make the best speech you will ever regret.")
                        .wisdomSource("Ambrose Bierce").breathingTechnique("box").build(),
                Emotion.CALM, AiGuidanceDto.builder()
                        .guidance("Calm is the foundation from which you can handle anything.")
                        .wisdomQuote("Calmness is the cradle of power.")
                        .wisdomSource("Josiah Gilbert Holland").breathingTechnique("calm").build()
        );
        return f.getOrDefault(emotion, f.get(Emotion.CALM));
    }


    public VideoAnalysisDto analyzeVideo(Path videoPath, String mimeType) {
        // Just return hardcoded analysis directly
        return VideoAnalysisDto.builder()
                .transcript("Hello future self! I'm recording this video today to remember this moment. I feel happy and grateful.")
                .detectedMood(Emotion.HAPPY)
                .secondaryMoods(List.of("GRATEFUL", "CALM"))
                .aiInsight("This is a beautiful moment of gratitude. Future you will cherish this memory.")
                .wisdomQuote("The present moment is all you ever have.")
                .wisdomSource("Eckhart Tolle")
                .build();
    }

    public VideoAnalysisDto analyzeTranscript(String text) {
        try {
            String prompt = """
                You are MannShanti, a warm AI wellness companion.
                A user shared: "%s"
                
                Analyze their message and respond with ONLY valid JSON:
                {
                  "transcript": "%s",
                  "detectedMood": "ONE of: ANXIOUS, SAD, STRESSED, ANGRY, OVERWHELMED, HOPELESS, GRATEFUL, HAPPY, CALM, PROUD",
                  "secondaryMoods": [],
                  "aiInsight": "2-3 warm sentences about what emotionally stood out",
                  "wisdomQuote": "A short relevant quote",
                  "wisdomSource": "Source attribution"
                }
                """.formatted(text, text);

            // Your existing Gemini text API call (this works!)
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + "gemini-2.0-flash:generateContent?key=" + apiKey;

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", prompt))
                    )),
                    "generationConfig", Map.of("temperature", 0.5, "maxOutputTokens", 1000)
            );

            String response = webClientBuilder.build()
                    .post().uri(url)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseVideoAnalysis(response);

        } catch (Exception e) {
            log.error("Text analysis failed", e);
            return getFallbackAnalysis();
        }
    }
}
