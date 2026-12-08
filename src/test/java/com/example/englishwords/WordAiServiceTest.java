package com.example.englishwords;

import com.example.englishwords.service.WordAiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Talks to a tiny local fake of the Gemini API to check the request and the parsing of the answer. */
class WordAiServiceTest {

    private HttpServer server;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestKey = new AtomicReference<>();

    private WordAiService start(int status, String responseBody, String apiKey) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestKey.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return new WordAiService(new ObjectMapper(), apiKey, "test-model", java.util.List.of("backup-model"),
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta");
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void parsesTheSuggestion() throws IOException {
        String answer = "{\\\"isEnglishWord\\\":true,\\\"term\\\":\\\"cheerful\\\",\\\"partOfSpeech\\\":\\\"adjective\\\","
                + "\\\"meaning\\\":\\\"Happy and positive.\\\",\\\"hungarian\\\":\\\"vidám\\\","
                + "\\\"example\\\":\\\"She gave us a cheerful smile.\\\"}";
        WordAiService ai = start(200,
                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + answer + "\"}]}}]}", "secret");

        WordAiService.Suggestion s = ai.suggest("cheerful");

        assertThat(s.isEnglishWord()).isTrue();
        assertThat(s.partOfSpeech()).isEqualTo("adjective");
        assertThat(s.hungarian()).isEqualTo("vidám");
        assertThat(s.example()).isEqualTo("She gave us a cheerful smile.");
        assertThat(requestPath.get()).isEqualTo("/v1beta/models/test-model:generateContent");
        assertThat(requestKey.get()).isEqualTo("secret");
        assertThat(requestBody.get()).contains("cheerful").contains("responseSchema").contains("application/json");
    }

    @Test
    void friendlyErrors() throws IOException {
        assertThatThrownBy(() -> start(429, "{}", "secret").suggest("cheerful"))
                .isInstanceOf(WordAiService.AiException.class).hasMessageContaining("limit");
        stop();
        assertThatThrownBy(() -> start(200, "{\"candidates\":[]}", "secret").suggest("cheerful"))
                .isInstanceOf(WordAiService.AiException.class).hasMessageContaining("no answer");
        stop();
        WordAiService notSetUp = start(200, "{}", " ");
        assertThat(notSetUp.isConfigured()).isFalse();
        assertThatThrownBy(() -> notSetUp.suggest("cheerful"))
                .isInstanceOf(WordAiService.AiException.class).hasMessageContaining("not set up");
    }

    @Test
    void busyMainModelFallsBackToTheBackupModel() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            boolean main = exchange.getRequestURI().getPath().contains("test-model");
            String answer = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{\\\"isEnglishWord\\\":true,"
                    + "\\\"term\\\":\\\"brave\\\",\\\"partOfSpeech\\\":\\\"adjective\\\",\\\"meaning\\\":\\\"m\\\","
                    + "\\\"hungarian\\\":\\\"bátor\\\",\\\"example\\\":\\\"Be brave.\\\"}\"}]}}]}";
            byte[] bytes = (main ? "{}" : answer).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(main ? 503 : 200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        WordAiService ai = new WordAiService(new ObjectMapper(), "secret", "test-model", java.util.List.of("backup-model"),
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta");

        assertThat(ai.suggest("brave").hungarian()).isEqualTo("bátor");
    }
}
