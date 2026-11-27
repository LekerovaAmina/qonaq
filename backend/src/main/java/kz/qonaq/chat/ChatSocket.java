package kz.qonaq.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.qonaq.auth.JwtService;
import kz.qonaq.auth.UserPrincipal;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket: ws://host/ws?token=<JWT>. Сервер сам присылает события
 * {"type":"message","bookingId":...} — приложение сразу подгружает новое сообщение.
 * Отправка сообщений остаётся через REST (валидация, перевод, сохранение в одном месте).
 */
@Component
public class ChatSocket extends TextWebSocketHandler {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ChatSocket.class);
    private final JwtService jwt;
    private final ObjectMapper json;
    private final Map<UUID, Set<WebSocketSession>> byUser = new ConcurrentHashMap<>();

    public ChatSocket(JwtService jwt, ObjectMapper json) {
        this.jwt = jwt;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession s) throws Exception {
        String q = s.getUri() == null ? null : s.getUri().getQuery();
        String token = q == null ? null : java.util.Arrays.stream(q.split("&")).filter(p -> p.startsWith("token=")).map(p -> p.substring(6)).findFirst().orElse(null);
        try {
            UserPrincipal p = jwt.parse(token);
            s.getAttributes().put("uid", p.id());
            byUser.computeIfAbsent(p.id(), k -> ConcurrentHashMap.newKeySet()).add(s);
        } catch (Exception e) {
            s.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
        Object uid = s.getAttributes().get("uid");
        if (uid != null) byUser.getOrDefault((UUID) uid, Set.of()).remove(s);
    }

    /** Есть ли у пользователя открытое приложение (тогда пуш не нужен). */
    public boolean online(UUID userId) {
        return !byUser.getOrDefault(userId, Set.of()).isEmpty();
    }

    public void send(UUID userId, Map<String, Object> event) {
        try {
            TextMessage msg = new TextMessage(json.writeValueAsString(event));
            for (WebSocketSession s : byUser.getOrDefault(userId, Set.of())) {
                if (s.isOpen()) synchronized (s) { s.sendMessage(msg); }
            }
        } catch (Exception e) {
            log.warn("WS: {}", e.getMessage());
        }
    }

    @Configuration
    @EnableWebSocket
    static class Config implements WebSocketConfigurer {
        private final ChatSocket handler;
        Config(ChatSocket handler) { this.handler = handler; }
        @Override
        public void registerWebSocketHandlers(WebSocketHandlerRegistry r) {
            r.addHandler(handler, "/ws").setAllowedOrigins("*");
        }
    }
}
