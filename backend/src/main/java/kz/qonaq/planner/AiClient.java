package kz.qonaq.planner;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM (Anthropic Claude Haiku) только пишет понятный текст по уже посчитанным данным.
 * Решения принимает алгоритм — так дешевле и предсказуемее. Ответы кэшируем на час.
 * Ключ хранится только на сервере, в приложение не попадает.
 */
@Component
public class AiClient {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AiClient.class);
    private final String key;
    private final String model;
    private final RestClient http;
    private record Cached(Instant at, String text) {}
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public AiClient(@Value("${qonaq.ai.anthropic-key}") String key, @Value("${qonaq.ai.model}") String model) {
        this.key = key;
        this.model = model;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(4000);
        f.setReadTimeout(20000);
        this.http = RestClient.builder().requestFactory(f).baseUrl("https://api.anthropic.com").build();
    }

    public boolean enabled() {
        return key != null && !key.isBlank();
    }

    public Optional<String> write(String cacheKey, String system, String prompt) {
        if (!enabled()) return Optional.empty();
        Cached c = cache.get(cacheKey);
        if (c != null && c.at().isAfter(Instant.now().minusSeconds(3600))) return Optional.of(c.text());
        try {
            Map<String, Object> body = Map.of("model", model, "max_tokens", 450, "system", system,
                    "messages", List.of(Map.of("role", "user", "content", prompt)));
            JsonNode res = http.post().uri("/v1/messages").header("x-api-key", key)
                    .header("anthropic-version", "2023-06-01").contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class);
            String text = res.path("content").path(0).path("text").asText("").trim();
            if (text.isEmpty()) return Optional.empty();
            cache.put(cacheKey, new Cached(Instant.now(), text));
            return Optional.of(text);
        } catch (Exception e) {
            log.warn("LLM недоступна, используем шаблон: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
