package kz.qonaq.park;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Пробки на дороге к парку через 2ГИС Routing API.
 * Сравниваем время в пути "сейчас, с текущими пробками" (traffic_mode=jam)
 * и "обычно в это время" (traffic_mode=statistics).
 *
 * ВАЖНО: формат запроса/ответа сверить с docs.2gis.com (Routing API) перед демо.
 * Если ключа нет или 2ГИС не ответил — возвращаем Optional.empty(), индекс считается без пробок.
 */
@Component
public class TwoGisClient {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TwoGisClient.class);
    private final String key;
    private final String url;
    private final RestClient http;

    public TwoGisClient(@Value("${qonaq.twogis.key}") String key, @Value("${qonaq.twogis.routing-url}") String url) {
        this.key = key;
        this.url = url;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        this.http = RestClient.builder().requestFactory(f).build();
    }

    public boolean enabled() {
        return key != null && !key.isBlank();
    }

    /**
     * Коэффициент пробок 0..1: 0 — как обычно или свободно, 1 — сильно хуже обычного.
     */
    public Optional<Double> trafficFactor(double fromLat, double fromLng, double toLat, double toLng) {
        if (!enabled()) return Optional.empty();
        try {
            Optional<Double> jam = duration(fromLat, fromLng, toLat, toLng, "jam");
            Optional<Double> usual = duration(fromLat, fromLng, toLat, toLng, "statistics");
            if (jam.isEmpty() || usual.isEmpty() || usual.get() <= 0) return Optional.empty();
            double ratio = jam.get() / usual.get();
            return Optional.of(Math.max(0, Math.min(1, (ratio - 1) * 2)));
        } catch (Exception e) {
            log.warn("2ГИС недоступен: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Double> duration(double fromLat, double fromLng, double toLat, double toLng, String trafficMode) {
        Map<String, Object> body = Map.of("points", List.of(Map.of("type", "stop", "lat", fromLat, "lon", fromLng), Map.of("type", "stop", "lat", toLat, "lon", toLng)), "transport", "driving", "route_mode", "fastest", "traffic_mode", trafficMode, "output", "summary");
        JsonNode res = http.post().uri(url + "?key={key}", key).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        // Формат сверен с docs.2gis.com (Routing API 7.0.0): status = "OK", result[].total_duration в секундах
        if (res == null || !"OK".equals(res.path("status").asText("OK"))) return Optional.empty();
        JsonNode first = res.path("result").path(0);
        if (first.isMissingNode() || !first.has("total_duration")) return Optional.empty();
        return Optional.of(first.get("total_duration").asDouble());
    }
}
