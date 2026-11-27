package kz.qonaq.chat;

import kz.qonaq.planner.AiClient;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.Optional;

/**
 * Переводчик через Claude (если задан ANTHROPIC_API_KEY). Сначала пробуем словарь типовых фраз —
 * это бесплатно и мгновенно; LLM зовём только для остального. Используется и в чате, и на экране «Переводчик».
 */
@Primary
@Component
public class AiTranslationClient implements TranslationClient {
    private static final Map<String, String> NAMES = Map.of("ru", "Russian", "en", "English", "zh", "Simplified Chinese", "kk", "Kazakh (Cyrillic script)");
    private final DemoTranslationClient phrases;
    private final AiClient ai;
    private String lastEngine = "none";

    public AiTranslationClient(DemoTranslationClient phrases, AiClient ai) {
        this.phrases = phrases;
        this.ai = ai;
    }

    @Override
    public Optional<String> translate(String text, String from, String to) {
        Optional<String> quick = phrases.translate(text, from, to);
        if (quick.isPresent()) { lastEngine = "phrasebook"; return quick; }
        if (!NAMES.containsKey(to) || text == null || text.isBlank()) return Optional.empty();
        String src = NAMES.getOrDefault(from, "the detected language");
        String system = "You are a translator for tourists in Kazakhstan. Translate the user's text from " + src + " to " + NAMES.get(to)
                + ". Keep names and numbers. Reply with the translation only, no comments, no quotes.";
        Optional<String> r = ai.write("tr:" + from + ":" + to + ":" + text, system, text);
        lastEngine = r.isPresent() ? "claude" : "none";
        return r;
    }

    public String lastEngine() {
        return lastEngine;
    }
}
