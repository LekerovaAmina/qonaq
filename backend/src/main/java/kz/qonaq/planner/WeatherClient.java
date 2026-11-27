package kz.qonaq.planner;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Прогноз погоды на 7 дней через Open-Meteo (бесплатно, без ключа). Кэш 1 час на точку. */
@Component
public class WeatherClient {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(WeatherClient.class);

    public record DayWeather(LocalDate date, double tMax, double tMin, int rainChance, int code) {
        public String emoji() {
            if (code >= 71 && code <= 86) return "❄️";
            if (code >= 51 || rainChance >= 60) return "🌧️";
            if (code >= 1 && code <= 3) return "⛅";
            if (code >= 45) return "🌫️";
            return "☀️";
        }
        public String shortRu() {
            return emoji() + " " + Math.round(tMax) + "°/" + Math.round(tMin) + "°, дождь " + rainChance + "%";
        }
    }

    private record Cached(Instant at, Map<LocalDate, DayWeather> days) {}
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();
    private final RestClient http;

    public WeatherClient() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        this.http = RestClient.builder().requestFactory(f).build();
    }

    public Map<LocalDate, DayWeather> forecast(double lat, double lng) {
        String key = Math.round(lat * 10) + ":" + Math.round(lng * 10);
        Cached c = cache.get(key);
        if (c != null && c.at().isAfter(Instant.now().minusSeconds(3600))) return c.days();
        Map<LocalDate, DayWeather> out = new HashMap<>();
        try {
            JsonNode d = http.get().uri("https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lng}"
                    + "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code"
                    + "&timezone=Asia%2FAlmaty&forecast_days=7", lat, lng).retrieve().body(JsonNode.class).path("daily");
            for (int i = 0; i < d.path("time").size(); i++) {
                LocalDate day = LocalDate.parse(d.path("time").get(i).asText());
                out.put(day, new DayWeather(day, d.path("temperature_2m_max").get(i).asDouble(),
                        d.path("temperature_2m_min").get(i).asDouble(),
                        d.path("precipitation_probability_max").get(i).asInt(0), d.path("weather_code").get(i).asInt(0)));
            }
            cache.put(key, new Cached(Instant.now(), out));
        } catch (Exception e) {
            log.warn("Погода недоступна: {}", e.getMessage());
            cache.put(key, new Cached(Instant.now().minusSeconds(3000), out)); // повторим через 10 минут
        }
        return out;
    }
}
