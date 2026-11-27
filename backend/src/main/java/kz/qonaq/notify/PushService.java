package kz.qonaq.notify;

import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.Map;

/**
 * Пуш-уведомления через Expo Push API (бесплатно, без ключа).
 * Токен приходит с телефона (POST /users/me/push-token). Работает в собранном APK/IPA,
 * в Expo Go на Android пуши недоступны.
 */
@Service
public class PushService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PushService.class);
    private final RestClient http = RestClient.create("https://exp.host");

    @Async
    public void send(String token, String title, String body, Map<String, Object> data) {
        if (token == null || !token.startsWith("ExponentPushToken")) return;
        try {
            http.post().uri("/--/api/v2/push/send").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("to", token, "title", title, "body", body, "sound", "default", "data", data == null ? Map.of() : data))
                    .retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.warn("Пуш не отправлен: {}", e.getMessage());
        }
    }
}
