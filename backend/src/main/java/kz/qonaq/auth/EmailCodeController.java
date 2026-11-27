package kz.qonaq.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kz.qonaq.common.ApiException;
import kz.qonaq.notify.MailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Подтверждение почты и сброс пароля 6-значным кодом.
 * Код живёт 15 минут, 5 попыток, в базе хранится только его хэш.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class EmailCodeController {
    private static final SecureRandom RND = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final MailService mail;
    private final boolean devReturnCode;

    public EmailCodeController(JdbcTemplate jdbc, UserRepository users, PasswordEncoder encoder, MailService mail,
                               @Value("${qonaq.mail.dev-return-code}") boolean devReturnCode) {
        this.jdbc = jdbc;
        this.users = users;
        this.encoder = encoder;
        this.mail = mail;
        this.devReturnCode = devReturnCode;
    }

    /** Создаёт код, отправляет письмо. В dev-режиме без SMTP возвращает код, чтобы показать сценарий. */
    public Map<String, Object> issue(User u, String purpose) {
        String code = String.format("%06d", RND.nextInt(1_000_000));
        jdbc.update("update email_codes set used = true where user_id = ? and purpose = ? and not used", u.getId(), purpose);
        jdbc.update("insert into email_codes(user_id, purpose, code_hash, expires_at) values (?,?,?,?)",
                u.getId(), purpose, encoder.encode(code), Timestamp.from(Instant.now().plusSeconds(900)));
        boolean verify = purpose.equals("VERIFY");
        mail.send(u.getEmail(), verify ? "Qonaq: код подтверждения почты" : "Qonaq: сброс пароля",
                (verify ? "Ваш код подтверждения: " : "Код для сброса пароля: ") + code + "\nКод действует 15 минут. Если это были не вы — просто игнорируйте письмо.");
        return (devReturnCode && !mail.configured()) ? Map.of("sent", true, "devCode", code) : Map.of("sent", true);
    }

    private void consume(User u, String purpose, String code) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select id, code_hash, attempts from email_codes where user_id = ? and purpose = ? and not used and expires_at > now() order by created_at desc limit 1",
                u.getId(), purpose);
        if (rows.isEmpty()) throw ApiException.badRequest("CODE_EXPIRED", "Код истёк — запросите новый");
        Map<String, Object> r = rows.get(0);
        UUID id = (UUID) r.get("id");
        if (((Number) r.get("attempts")).intValue() >= 5) throw ApiException.badRequest("TOO_MANY_ATTEMPTS", "Слишком много попыток — запросите новый код");
        if (!encoder.matches(code, (String) r.get("code_hash"))) {
            jdbc.update("update email_codes set attempts = attempts + 1 where id = ?", id);
            throw ApiException.badRequest("WRONG_CODE", "Неверный код");
        }
        jdbc.update("update email_codes set used = true where id = ?", id);
    }

    public record CodeRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}

    @PostMapping("/verify-email")
    @Transactional
    public AuthController.UserDto verify(@Valid @RequestBody CodeRequest req) {
        User u = users.findById(UserPrincipal.current().id()).orElseThrow(() -> ApiException.notFound("Пользователь"));
        if (!u.isEmailVerified()) {
            consume(u, "VERIFY", req.code());
            u.setEmailVerified(true);
        }
        return AuthController.UserDto.from(u);
    }

    @PostMapping("/resend-code")
    public Map<String, Object> resend() {
        User u = users.findById(UserPrincipal.current().id()).orElseThrow(() -> ApiException.notFound("Пользователь"));
        if (u.isEmailVerified()) return Map.of("sent", false, "alreadyVerified", true);
        return issue(u, "VERIFY");
    }

    public record ForgotRequest(@Email @NotBlank String email) {}

    /** Всегда отвечаем одинаково — чтобы нельзя было проверить, есть ли такой email. */
    @PostMapping("/forgot-password")
    public Map<String, Object> forgot(@Valid @RequestBody ForgotRequest req) {
        return users.findByEmailIgnoreCase(req.email()).map(u -> issue(u, "RESET")).orElse(Map.of("sent", true));
    }

    public record ResetRequest(@Email @NotBlank String email, @NotBlank @Pattern(regexp = "\\d{6}") String code,
                               @NotBlank @Size(min = 6) String newPassword) {}

    @PostMapping("/reset-password")
    @Transactional
    public Map<String, Object> reset(@Valid @RequestBody ResetRequest req) {
        User u = users.findByEmailIgnoreCase(req.email()).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "WRONG_CODE", "Неверный код"));
        consume(u, "RESET", req.code());
        u.setPasswordHash(encoder.encode(req.newPassword()));
        u.setEmailVerified(true); // код пришёл на почту — значит, она настоящая
        return Map.of("ok", true);
    }
}
