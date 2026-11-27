package kz.qonaq.rules;

import org.springframework.stereotype.Service;

import java.util.List;

/** Разговорник "за столом и в дороге". Небольшой и статичный — приложение кладёт его в офлайн. */
@Service
public class PhrasebookService {

    /** kk — по-казахски, translit — как читать латиницей, audio — имя mp3 в приложении (assets/audio). */
    public record Phrase(String key, String kk, String translit, String ru, String en, String zh, String audio) {}

    private static final List<Phrase> PHRASES = List.of(
            new Phrase("hello", "Сәлеметсіз бе", "Salemetsiz be", "Здравствуйте", "Hello (polite)", "您好", "hello.mp3"),
            new Phrase("thanks", "Рахмет", "Rakhmet", "Спасибо", "Thank you", "谢谢", "thanks.mp3"),
            new Phrase("yes", "Иә", "Iya", "Да", "Yes", "是", "yes.mp3"),
            new Phrase("no", "Жоқ", "Zhoq", "Нет", "No", "不", "no.mp3"),
            new Phrase("tasty", "Өте дәмді", "Ote dämdi", "Очень вкусно", "Very tasty", "很好吃", "tasty.mp3"),
            new Phrase("sorry", "Кешіріңіз", "Keshiriñiz", "Извините", "Excuse me / Sorry", "对不起", "sorry.mp3"),
            new Phrase("how_much", "Қанша тұрады?", "Qansha turady?", "Сколько стоит?", "How much is it?", "多少钱？", "how_much.mp3"),
            new Phrase("enough_tea", "Рахмет, жетеді", "Rakhmet, zhetedi", "Спасибо, достаточно", "Thank you, that's enough", "谢谢，够了", "enough.mp3"),
            new Phrase("help", "Көмектесіңізші!", "Kömektesiñizshi!", "Помогите!", "Help!", "救命！", "help.mp3"),
            new Phrase("bye", "Сау болыңыз", "Sau bolyñyz", "До свидания", "Goodbye", "再见", "bye.mp3")
    );

    public List<Phrase> all() {
        return PHRASES;
    }
}
