package kz.qonaq.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kz.qonaq.auth.User;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.auth.UserRepository;
import kz.qonaq.booking.Booking;
import kz.qonaq.booking.BookingRepository;
import kz.qonaq.common.ApiException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Чат внутри брони с автопереводом на язык собеседника.
 * Для MVP — REST + опрос раз в 3 секунды (параметр since). WebSocket — следующий шаг.
 */
@RestController
@RequestMapping("/api/v1/chats")
public class ChatController {
    private final MessageRepository messages;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final TranslationClient translator;


    public record SendRequest(@NotBlank @Size(max = 2000) String text) {
    }


    public record MessageDto(UUID id, UUID senderId, boolean mine, String text, String original, String langOriginal, boolean translated, Instant createdAt) {
    }

    @GetMapping("/{bookingId}/messages")
    @Transactional(readOnly = true)
    public List<MessageDto> list(@PathVariable UUID bookingId, @RequestParam(required = false) Instant since) {
        UUID me = UserPrincipal.current().id();
        checkParticipant(bookingId, me);
        List<Message> list = since == null ? messages.findByBookingIdOrderByCreatedAtAsc(bookingId) : messages.findByBookingIdAndCreatedAtAfterOrderByCreatedAtAsc(bookingId, since);
        return list.stream().map(m -> toDto(m, me)).toList();
    }

    @PostMapping("/{bookingId}/messages")
    @Transactional
    public MessageDto send(@PathVariable UUID bookingId, @Valid @RequestBody SendRequest req) {
        UUID me = UserPrincipal.current().id();
        UUID other = checkParticipant(bookingId, me);
        String fromLang = users.findById(me).map(User::getLanguage).orElse("en");
        String toLang = users.findById(other).map(User::getLanguage).orElse("en");
        Message m = new Message();
        m.setBookingId(bookingId);
        m.setSenderId(me);
        m.setTextOriginal(req.text());
        m.setLangOriginal(fromLang);
        translator.translate(req.text(), fromLang, toLang).ifPresent(t -> {
            m.setTextTranslated(t);
            m.setLangTranslated(toLang);
        });
        Message saved = messages.save(m);
        // Мгновенно — по WebSocket обоим; если получатель не в приложении — пуш на телефон
        Map<String, Object> ev = Map.of("type", "message", "bookingId", bookingId.toString());
        socket.send(other, ev);
        socket.send(me, ev);
        if (!socket.online(other)) {
            users.findById(other).ifPresent(u -> push.send(u.getPushToken(), "Новое сообщение",
                    saved.getTextTranslated() != null ? saved.getTextTranslated() : saved.getTextOriginal(), Map.of("bookingId", bookingId.toString())));
        }
        return toDto(saved, me);
    }

    /**
     * Возвращает ID собеседника или бросает 403
     */
    private UUID checkParticipant(UUID bookingId, UUID me) {
        Booking b = bookings.findDetailed(bookingId).orElseThrow(() -> ApiException.notFound("Бронь"));
        UUID hostId = b.getSlot().getExperience().getOwner().getId();
        if (me.equals(b.getTouristId())) return hostId;
        if (me.equals(hostId)) return b.getTouristId();
        throw ApiException.forbidden();
    }

    /**
     * Отправитель видит свой текст, получатель — перевод (если он есть)
     */
    private MessageDto toDto(Message m, UUID me) {
        boolean mine = m.getSenderId().equals(me);
        boolean hasTranslation = m.getTextTranslated() != null;
        String shown = (!mine && hasTranslation) ? m.getTextTranslated() : m.getTextOriginal();
        return new MessageDto(m.getId(), m.getSenderId(), mine, shown, m.getTextOriginal(), m.getLangOriginal(), !mine && hasTranslation, m.getCreatedAt());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private ChatSocket socket;
    @org.springframework.beans.factory.annotation.Autowired
    private kz.qonaq.notify.PushService push;

    public ChatController(final MessageRepository messages, final BookingRepository bookings, final UserRepository users, final TranslationClient translator) {
        this.messages = messages;
        this.bookings = bookings;
        this.users = users;
        this.translator = translator;
    }
}
