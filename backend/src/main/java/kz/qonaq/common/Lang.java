package kz.qonaq.common;

/** Выбор текста по языку: ru/kk → русский, zh → китайский (если есть), иначе английский. */
public final class Lang {
    private Lang() {}

    public static String pick(String lang, String ru, String en) {
        return pick(lang, ru, en, null);
    }

    public static String pick(String lang, String ru, String en, String zh) {
        if (lang == null) return en != null ? en : ru;
        return switch (lang) {
            case "ru", "kk" -> ru != null ? ru : en;
            case "zh" -> zh != null ? zh : (en != null ? en : ru);
            default -> en != null ? en : ru;
        };
    }
}
