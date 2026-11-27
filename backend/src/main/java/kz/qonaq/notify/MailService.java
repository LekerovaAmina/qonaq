package kz.qonaq.notify;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Отправка писем. SMTP задаётся переменными MAIL_HOST/MAIL_USER/MAIL_PASSWORD
 * (подойдёт Gmail с паролем приложения, Mail.ru, SendGrid SMTP).
 * Без SMTP письмо пишется в лог — для локального демо.
 */
@Service
public class MailService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MailService.class);
    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> sender, @Value("${spring.mail.host:}") String host, @Value("${qonaq.mail.from}") String from) {
        this.sender = sender;
        this.host = host;
        this.from = from;
    }

    public boolean configured() {
        return host != null && !host.isBlank() && sender.getIfAvailable() != null;
    }

    public void send(String to, String subject, String text) {
        if (!configured()) {
            log.info("📧 [DEV, SMTP не настроен] письмо для {}: {} — {}", to, subject, text);
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(text);
            sender.getObject().send(m);
        } catch (Exception e) {
            log.warn("Письмо не отправлено ({}): {}", to, e.getMessage());
        }
    }
}
