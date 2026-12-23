package com.example.render;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class LunchAi {
    private final String key;
    private final String model;
    private final JsonMapper json = new JsonMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private long nextRequest;

    public LunchAi(@Value("${OPENAI_API_KEY:}") String key,
                   @Value("${OPENAI_MODEL:gpt-5-mini}") String model) {
        this.key = key.strip();
        this.model = model;
    }

    public boolean enabled() { return !key.isBlank(); }

    // One shared limit per running application, including anonymous visitors.
    private synchronized boolean acquire() {
        long now = System.currentTimeMillis();
        if (now < nextRequest) return false;
        nextRequest = now + 10000;
        return true;
    }

    public record Pick(String menu, String reason) {}

    public Pick recommend(List<String> names, String preference) throws IOException, InterruptedException {
        if (!enabled() || !acquire()) return null;
        var schema = Map.of("type", "object", "additionalProperties", false,
            "properties", Map.of("menu", Map.of("type", "string", "enum", names),
                                 "reason", Map.of("type", "string")),
            "required", List.of("menu", "reason"));
        var payload = Map.of(
            "model", model, "store", false, "max_output_tokens", 800,
            "input", "점심 후보 중 " + preference + "에 가장 어울리는 메뉴 하나를 선택하고 맛과 식감을 근거로 한국어 두 문장으로 추천해 줘. 후보: " + String.join(", ", names),
            "text", Map.of("format", Map.of("type", "json_schema", "name", "lunch", "strict", true, "schema", schema)));
        var request = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/responses"))
            .timeout(Duration.ofSeconds(20))
            .header("Authorization", "Bearer " + key)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("OpenAI HTTP " + response.statusCode());
        var result = json.readTree(response.body());
        if ("completed".equals(result.path("status").asString())) {
            for (var output : result.path("output")) {
                for (var part : output.path("content")) {
                    if ("output_text".equals(part.path("type").asString())) {
                        var pick = json.readValue(part.path("text").asString(), Pick.class);
                        if (names.contains(pick.menu()) && !pick.reason().isBlank()) return pick;
                    }
                }
            }
        }
        throw new IOException("Invalid recommendation");
    }
}
