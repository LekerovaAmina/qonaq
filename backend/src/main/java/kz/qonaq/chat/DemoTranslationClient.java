package kz.qonaq.chat;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Демо-переводчик: знает типовые фразы переписки хозяина и гостя на ru / en / zh / kk.
 * Хватает для сценария на защите. Заменяется на LLM-реализацию TranslationClient.
 */
@Component
public class DemoTranslationClient implements TranslationClient {

    /** Каждая строка — одна фраза на разных языках */
    private static final List<Map<String, String>> PHRASES = List.of(
            Map.of("ru", "Здравствуйте!", "en", "Hello!", "zh", "您好！", "kk", "Сәлеметсіз бе!"),
            Map.of("ru", "Спасибо!", "en", "Thank you!", "zh", "谢谢！", "kk", "Рахмет!"),
            Map.of("ru", "Во сколько встречаемся?", "en", "What time do we meet?", "zh", "我们几点见面？", "kk", "Қашан кездесеміз?"),
            Map.of("ru", "Ждём вас в 19:00", "en", "We are waiting for you at 7 pm", "zh", "我们晚上七点等您", "kk", "Сізді 19:00-де күтеміз"),
            Map.of("ru", "Я опаздываю на 10 минут", "en", "I am 10 minutes late", "zh", "我会晚到十分钟", "kk", "Мен 10 минут кешігемін"),
            Map.of("ru", "Есть ли у вас аллергия?", "en", "Do you have any allergies?", "zh", "您有过敏吗？", "kk", "Сізде аллергия бар ма?"),
            Map.of("ru", "Я не ем свинину", "en", "I don't eat pork", "zh", "我不吃猪肉", "kk", "Мен шошқа етін жемеймін"),
            Map.of("ru", "Можно прийти с ребёнком?", "en", "Can I come with a child?", "zh", "可以带孩子来吗？", "kk", "Баламен келуге бола ма?"),
            Map.of("ru", "Конечно, будем рады!", "en", "Of course, you are welcome!", "zh", "当然，欢迎！", "kk", "Әрине, қуанамыз!"),
            Map.of("ru", "Где вас встретить?", "en", "Where should I meet you?", "zh", "我在哪里和您见面？", "kk", "Сізді қай жерден күтіп алайын?")
    );

    @Override
    public Optional<String> translate(String text, String fromLang, String toLang) {
        if (text == null || fromLang == null || toLang == null) return Optional.empty();
        if (fromLang.equals(toLang)) return Optional.of(text);
        String norm = normalize(text);
        for (Map<String, String> row : PHRASES) {
            String src = row.get(fromLang);
            if (src != null && normalize(src).equals(norm)) {
                return Optional.ofNullable(row.get(toLang));
            }
        }
        return Optional.empty();
    }

    private static String normalize(String s) {
        return s.toLowerCase().replaceAll("[\\p{Punct}！？。，]", "").trim();
    }
}
