package com.mannshanti.group71.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mannshanti.group71.dto.request.AiGuidanceDto;
import com.mannshanti.group71.model.Emotion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClaudeAiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.model:gemini-2.0-flash}")
    private String model;

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    public AiGuidanceDto getGuidance(Emotion emotion, String userNote) {
        try {
            String prompt = buildPrompt(emotion, userNote);

            // Gemini REST endpoint — API key goes as a query param
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;

            WebClient client = webClientBuilder.build();

            // Gemini request body structure
            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(
                                    Map.of("text", prompt)
                            ))
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.7,
                            "maxOutputTokens", 1000
                    )
            );

            String response = client.post()
                    .uri(url)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseGeminiResponse(response);

        } catch (Exception e) {
            log.error("Gemini API call failed, using fallback guidance", e);
            return getFallbackGuidance(emotion);
        }
    }

    private String buildPrompt(Emotion emotion, String userNote) {
        String noteContext = (userNote != null && !userNote.isBlank())
                ? "\nThey also shared: \"" + userNote + "\""
                : "";

        return """
            You are MannShanti, a warm and empathetic AI wellness companion. A user is feeling %s right now.%s

            Respond with ONLY a valid JSON object (no markdown, no explanation) in this exact format:
            {
              "guidance": "A warm, personal 2-3 sentence message that speaks directly to what they're going through. Sound like a caring friend, not a therapist. Don't be generic.",
              "wisdomQuote": "A short, powerful quote from ancient wisdom (Stoicism, Bhagavad Gita, Buddhist teachings, Rumi, Marcus Aurelius, etc.) that is directly relevant to this emotion.",
              "wisdomSource": "The source attribution, e.g. 'Marcus Aurelius, Meditations' or 'Bhagavad Gita, Chapter 2'",
              "breathingTechnique": "Either 'box' for overwhelming/stressed/angry, '478' for anxious/hopeless, or 'calm' for sad/grateful/happy"
            }

            Make the guidance feel deeply personal to the emotion "%s". The wisdom quote must be genuinely relevant, not generic positivity.
            """.formatted(emotion.toString().toLowerCase(), noteContext, emotion.toString().toLowerCase());
    }

    private AiGuidanceDto parseGeminiResponse(String response) throws Exception {
        JsonNode root = objectMapper.readTree(response);

        // Gemini response path: candidates[0].content.parts[0].text
        String content = root
                .path("candidates").get(0)
                .path("content")
                .path("parts").get(0)
                .path("text").asText();

        // Clean potential markdown fences
        content = content.replaceAll("```json", "").replaceAll("```", "").trim();

        JsonNode parsed = objectMapper.readTree(content);

        return AiGuidanceDto.builder()
                .guidance(parsed.path("guidance").asText())
                .wisdomQuote(parsed.path("wisdomQuote").asText())
                .wisdomSource(parsed.path("wisdomSource").asText())
                .breathingTechnique(parsed.path("breathingTechnique").asText("calm"))
                .build();
    }

    private AiGuidanceDto getFallbackGuidance(Emotion emotion) {
        // Fallback wisdom when API is unavailable
        Map<Emotion, AiGuidanceDto> fallbacks = Map.of(
                Emotion.ANXIOUS, AiGuidanceDto.builder()
                        .guidance("Anxiety is your mind trying to protect you. Right now, in this moment, you are safe. Let's slow down together and breathe through this.")
                        .wisdomQuote("You have power over your mind, not outside events. Realize this, and you will find strength.")
                        .wisdomSource("Marcus Aurelius, Meditations")
                        .breathingTechnique("478")
                        .build(),
                Emotion.STRESSED, AiGuidanceDto.builder()
                        .guidance("You're carrying a lot right now, and that weight is real. But stress means you care — about something important. Let's find some space in all of this.")
                        .wisdomQuote("Do not anticipate trouble, or worry about what may never happen. Keep in the sunlight.")
                        .wisdomSource("Benjamin Franklin")
                        .breathingTechnique("box")
                        .build(),
                Emotion.SAD, AiGuidanceDto.builder()
                        .guidance("Sadness is not weakness — it's the cost of caring deeply. You don't have to rush past this feeling. Sit with it gently, then let it move through you.")
                        .wisdomQuote("Out of suffering have emerged the strongest souls; the most massive characters are seared with scars.")
                        .wisdomSource("Khalil Gibran")
                        .breathingTechnique("calm")
                        .build(),
                Emotion.OVERWHELMED, AiGuidanceDto.builder()
                        .guidance("When everything feels like too much, it means you've been strong for too long without rest. You don't have to solve everything right now. Just this breath.")
                        .wisdomQuote("It is not that I'm so smart, it's just that I stay with problems longer.")
                        .wisdomSource("Albert Einstein")
                        .breathingTechnique("box")
                        .build(),
                Emotion.GRATEFUL, AiGuidanceDto.builder()
                        .guidance("What a beautiful thing — to pause and notice what's good. Gratitude is one of the most powerful things a human can feel. Soak this in.")
                        .wisdomQuote("Enough is a feast.")
                        .wisdomSource("Buddhist Proverb")
                        .breathingTechnique("calm")
                        .build(),
                Emotion.HOPELESS, AiGuidanceDto.builder()
                        .guidance("When hope feels far away, remember — you have survived every single hard day until now. That's not nothing. That's everything.")
                        .wisdomQuote("Even the darkest night will end and the sun will rise.")
                        .wisdomSource("Victor Hugo, Les Misérables")
                        .breathingTechnique("478")
                        .build(),
                Emotion.HAPPY, AiGuidanceDto.builder()
                        .guidance("Hold onto this feeling — really feel it. Happiness is not accidental. Something in your life is working. Notice it.")
                        .wisdomQuote("The present moment always will have been.")
                        .wisdomSource("Stoic Philosophy")
                        .breathingTechnique("calm")
                        .build(),
                Emotion.PROUD, AiGuidanceDto.builder()
                        .guidance("You earned this feeling. Don't dismiss it, don't minimize it — pride in your own growth is one of the healthiest things you can feel. Well done.")
                        .wisdomQuote("With the realization of one's own potential and self-confidence in one's ability, one can build a better world.")
                        .wisdomSource("Dalai Lama")
                        .breathingTechnique("calm")
                        .build(),
                Emotion.ANGRY, AiGuidanceDto.builder()
                        .guidance("Anger is information. It's telling you that something matters deeply to you. Before you act on it, let's breathe and understand what it's really saying.")
                        .wisdomQuote("Speak when you are angry, and you will make the best speech you will ever regret.")
                        .wisdomSource("Ambrose Bierce")
                        .breathingTechnique("box")
                        .build(),
                Emotion.CALM, AiGuidanceDto.builder()
                        .guidance("Calm is not the absence of life — it's the foundation from which you can handle anything. This is a good moment. Let it anchor you.")
                        .wisdomQuote("Calmness is the cradle of power.")
                        .wisdomSource("Josiah Gilbert Holland")
                        .breathingTechnique("calm")
                        .build()
        );

        return fallbacks.getOrDefault(emotion, fallbacks.get(Emotion.CALM));
    }
}