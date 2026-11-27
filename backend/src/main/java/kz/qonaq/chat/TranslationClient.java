package kz.qonaq.chat;

import java.util.Optional;

/**
 * Перевод сообщений чата. На демо — DemoTranslationClient со словарём типовых фраз.
 * Для продакшена: реализация через API LLM или переводчика (новый класс, остальной код не меняется).
 */
public interface TranslationClient {
    /** Пустой Optional — перевести не удалось, показываем оригинал. */
    Optional<String> translate(String text, String fromLang, String toLang);
}
