package com.example.englishwords.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Asks Google Gemini (free tier) for the part of speech, English meaning, Hungarian meaning
 * and an example sentence of an English word.
 * The API key comes from the GEMINI_API_KEY environment variable or application-local.properties.
 */
@Service
public class WordAiService {

    /** What the AI suggests for one word. */
    public record Suggestion(boolean isEnglishWord, String term, String partOfSpeech,
                             String meaning, String hungarian, String example) {
    }

    /** The AI could not be used; the message is safe to show to the learner. */
    public static class AiException extends RuntimeException {
        public AiException(String message) {
            super(message);
        }
    }

    private static final Logger log = LoggerFactory.getLogger(WordAiService.class);

    private final RestClient http;
    private final ObjectMapper json;
    private final String apiKey;
    /** The main model first, then the backup models tried when Gemini is busy. */
    private final List<String> models;

    public WordAiService(ObjectMapper json,
                         @Value("${ai.gemini.api-key:}") String apiKey,
                         @Value("${ai.gemini.model:gemini-flash-latest}") String model,
                         @Value("${ai.gemini.fallback-models:gemini-flash-lite-latest}") List<String> fallbackModels,
                         @Value("${ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(10));
        timeouts.setReadTimeout(Duration.ofSeconds(60));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(timeouts).build();
        this.json = json;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.models = java.util.stream.Stream.concat(java.util.stream.Stream.of(model), fallbackModels.stream())
                .map(String::trim).filter(m -> !m.isEmpty()).distinct().toList();
    }

    /** True when an API key is set, so the AI can be used. */
    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /**
     * Looks up a word.
     *
     * @throws AiException when the AI is not configured, cannot be reached or gives an unusable answer
     */
    public Suggestion suggest(String term) {
        if (!isConfigured()) {
            throw new AiException("The AI is not set up yet (no GEMINI_API_KEY). Please fill in the details yourself.");
        }
        Map<String, Object> request = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt(term))))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", schema()));
        RestClientResponseException busy = null;
        for (String m : models) {
            try {
                return parse(call(m, request));
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (status == 429 || status == 404 || status >= 500) {
                    // Overloaded, out of free quota or no such model: try the next model.
                    log.warn("Gemini model {} returned {}, trying the next model", m, status);
                    busy = e;
                    continue;
                }
                throw friendly(e, m);
            } catch (AiException e) {
                throw e;
            } catch (RuntimeException e) {
                log.warn("Could not reach Gemini", e);
                throw new AiException("Could not reach the AI. Check your internet connection, or fill in the details yourself.");
            }
        }
        throw friendly(busy, models.get(models.size() - 1));
    }

    private JsonNode call(String m, Map<String, Object> request) {
        byte[] body = http.post()
                .uri("/models/{model}:generateContent", m)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(byte[].class);
        try {
            // Read raw bytes so Hungarian letters stay correct whatever charset header comes back.
            return json.readTree(body == null ? new byte[]{'{', '}'} : body);
        } catch (Exception e) {
            log.warn("Gemini sent something that is not JSON");
            throw new AiException("The AI's answer could not be read. Please fill in the details yourself.");
        }
    }

    /** Turns an HTTP error from Gemini into a message the learner can understand. */
    private static AiException friendly(RestClientResponseException e, String model) {
        log.warn("Gemini returned {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
        int status = e.getStatusCode().value();
        if (status == 429) {
            return new AiException("The free AI limit was reached. Wait a minute and try again, or fill in the details yourself.");
        }
        if (status == 400 || status == 401 || status == 403) {
            return new AiException("The AI refused the request. Check that the Gemini API key is correct.");
        }
        if (status == 404) {
            return new AiException("The AI model \"" + model + "\" was not found. Change ai.gemini.model in the settings.");
        }
        return new AiException("The AI is very busy right now. Try again in a minute, or fill in the details yourself.");
    }

    private static String prompt(String term) {
        return """
                You help a Hungarian learner of English build vocabulary flashcards.
                For the English word "%s" give:
                - isEnglishWord: false if it is not a real English word (for example a typo), otherwise true
                - term: the word, spelled correctly in its base form
                - partOfSpeech: its most common part of speech
                - meaning: a short, simple English definition (one sentence, under 20 words)
                - hungarian: the Hungarian translation, one to three words separated by commas
                - example: one simple English example sentence, under 15 words, that contains the
                  exact word "%s" unchanged (not a plural or another form of it)
                """.formatted(term, term);
    }

    private static Map<String, Object> schema() {
        Map<String, Object> text = Map.of("type", "STRING");
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "isEnglishWord", Map.of("type", "BOOLEAN"),
                        "term", text,
                        "partOfSpeech", Map.of("type", "STRING", "enum", WordService.PARTS_OF_SPEECH),
                        "meaning", text,
                        "hungarian", text,
                        "example", text),
                "required", List.of("isEnglishWord", "term", "partOfSpeech", "meaning", "hungarian", "example"),
                "propertyOrdering", List.of("isEnglishWord", "term", "partOfSpeech", "meaning", "hungarian", "example"));
    }

    private Suggestion parse(JsonNode response) {
        try {
            String text = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if (text.isBlank()) {
                log.warn("Gemini gave no text: {}", response);
                throw new AiException("The AI gave no answer for this word. Please fill in the details yourself.");
            }
            return json.readValue(text, Suggestion.class);
        } catch (AiException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Could not read Gemini's answer: {}", response, e);
            throw new AiException("The AI's answer could not be read. Please fill in the details yourself.");
        }
    }
}
