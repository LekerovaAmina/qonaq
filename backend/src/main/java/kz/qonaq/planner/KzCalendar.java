package kz.qonaq.planner;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

/**
 * Праздники и каникулы Казахстана — косвенные признаки того, сколько жителей в городе.
 * Даты каникул примерные (МОН РК утверждает каждый год) — сверить перед запуском.
 * Ораза айт и Курбан айт — плавающие даты, добавлять ежегодно.
 */
public final class KzCalendar {
    private KzCalendar() {}

    /** cityKey: null = вся страна, иначе ключ города (ASTANA, ALMATY...) */
    public record Holiday(MonthDay day, int lengthDays, String nameRu, String nameEn, String whatRu, String whatEn, String cityKey) {}

    public static final List<Holiday> HOLIDAYS = List.of(
        new Holiday(MonthDay.of(1, 1), 2, "Новый год", "New Year", "ёлки и гуляния на главных площадях", "Christmas trees and festivities on main squares", null),
        new Holiday(MonthDay.of(3, 8), 1, "8 Марта", "Women's Day", "цветы и концерты", "flowers and concerts", null),
        new Holiday(MonthDay.of(3, 21), 3, "Наурыз", "Nauryz", "юрты, наурыз-коже, айтыс, кокпар и национальные игры", "yurts, nauryz-kozhe, aitys, kokpar and national games", null),
        new Holiday(MonthDay.of(5, 1), 1, "День единства народа Казахстана", "Unity Day", "концерты всех народов страны", "concerts of all peoples of the country", null),
        new Holiday(MonthDay.of(5, 9), 1, "День Победы", "Victory Day", "парад памяти и концерты", "memorial parade and concerts", null),
        new Holiday(MonthDay.of(7, 6), 1, "День столицы", "Capital Day", "салют, концерты и фестивали в Астане", "fireworks, concerts and festivals in Astana", "ASTANA"),
        new Holiday(MonthDay.of(8, 30), 1, "День Конституции", "Constitution Day", "городские концерты", "city concerts", null),
        new Holiday(MonthDay.of(10, 25), 1, "День Республики", "Republic Day", "концерты и ярмарки", "concerts and fairs", null),
        new Holiday(MonthDay.of(12, 16), 2, "День Независимости", "Independence Day", "праздничные концерты и салют", "festive concerts and fireworks", null)
    );

    /** Религиозные праздники с плавающей датой — по календарю ДУМК (может сдвинуться на день). */
    public record Dated(LocalDate date, Holiday holiday) {}
    public static final List<Dated> DATED = List.of(
        new Dated(LocalDate.of(2027, 3, 9), new Holiday(MonthDay.of(3, 9), 1, "Ораза айт", "Oraza Ait (Eid al-Fitr)", "праздничная молитва, угощения и визиты к родным", "festive prayer, treats and family visits", null)),
        new Dated(LocalDate.of(2027, 5, 16), new Holiday(MonthDay.of(5, 16), 3, "Курбан айт", "Kurban Ait (Eid al-Adha)", "жертвоприношение, угощение соседей и гостей", "sacrifice and treating neighbours and guests", null))
    );

    public static List<Holiday> on(LocalDate day) {
        List<Holiday> out = new ArrayList<>();
        for (Dated d : DATED) {
            if (!day.isBefore(d.date()) && day.isBefore(d.date().plusDays(d.holiday().lengthDays()))) out.add(d.holiday());
        }
        for (Holiday h : HOLIDAYS) {
            LocalDate start = h.day().atYear(day.getYear());
            if (!day.isBefore(start) && day.isBefore(start.plusDays(h.lengthDays()))) out.add(h);
        }
        return out;
    }

    public record Upcoming(Holiday holiday, LocalDate date, long inDays) {}

    public static List<Upcoming> upcoming(LocalDate from, int withinDays) {
        List<Upcoming> out = new ArrayList<>();
        for (Holiday h : HOLIDAYS) {
            LocalDate d = h.day().atYear(from.getYear());
            if (d.plusDays(h.lengthDays()).isBefore(from)) d = d.plusYears(1);
            long in = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(from, d));
            if (in <= withinDays) out.add(new Upcoming(h, d, in));
        }
        for (Dated dd : DATED) {
            long in = java.time.temporal.ChronoUnit.DAYS.between(from, dd.date());
            if (in >= 0 && in <= withinDays) out.add(new Upcoming(dd.holiday(), dd.date(), in));
        }
        out.sort(java.util.Comparator.comparing(Upcoming::date));
        return out;
    }

    /** Школьные каникулы (примерно): семьи уезжают из городов на природу или в отпуск. */
    public static boolean schoolHolidays(LocalDate d) {
        int m = d.getMonthValue(), day = d.getDayOfMonth();
        if (m >= 6 && m <= 8) return true;
        if ((m == 12 && day >= 30) || (m == 1 && day <= 8)) return true;
        if (m == 3 && day >= 20 && day <= 29) return true;
        return (m == 10 && day >= 27) || (m == 11 && day <= 2);
    }
}
