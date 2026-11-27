package kz.qonaq.planner;

import kz.qonaq.common.Lang;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/planner")
public class PlannerController {
    private final PlannerService planner;
    private final AiClient ai;

    public PlannerController(PlannerService planner, AiClient ai) {
        this.planner = planner;
        this.ai = ai;
    }

    /** «Куда дальше»: топ-5 мест на 3 дня + праздники + текст от AI (или шаблон). */
    @GetMapping("/next")
    public PlannerService.Plan next(@RequestParam(required = false) UUID fromPlaceId, @RequestParam(defaultValue = "ru") String lang) {
        PlannerService.Plan p = planner.compute(fromPlaceId, lang);
        String facts = p.suggestions().stream().map(s -> "- " + s.name() + " (" + s.cityName() + "), лучший день " + s.bestDay()
                + ", оценка " + s.score() + "/100, загруженность " + s.crowdIndex() + "/100, " + s.distanceKm() + " км"
                + (s.weather() != null ? ", погода " + s.weather() : "") + "; причины: " + String.join("; ", s.reasons()))
                .collect(Collectors.joining("\n"));
        String hol = p.holidays().stream().limit(2).map(h -> h.name() + " через " + h.inDays() + " дн. (" + h.where() + ")").collect(Collectors.joining(", "));
        String langName = switch (lang) { case "en" -> "English"; case "zh" -> "Chinese"; case "kk" -> "Kazakh"; default -> "Russian"; };
        String system = "Ты — дружелюбный гид по Казахстану в приложении Qonaq. Пиши кратко (4–6 предложений), без выдумок: "
                + "используй только факты из данных. Объясни туристу, куда поехать дальше и в какой день, и почему (погода, людность, праздник). "
                + "Ответь на языке: " + langName + ".";
        String prompt = "Сегодня " + LocalDate.now(ZoneId.of("Asia/Almaty")) + ". Турист сейчас: " + (p.fromName() != null ? p.fromName() : "Алматы")
                + ".\nВарианты (уже отсортированы алгоритмом):\n" + facts + "\nБлижайшие праздники: " + (hol.isEmpty() ? "нет" : hol);
        String key = fromPlaceId + ":" + lang + ":" + LocalDate.now() + ":" + facts.hashCode();
        return ai.write(key, system, prompt)
                .map(t -> new PlannerService.Plan(p.fromName(), p.suggestions(), p.holidays(), t, true))
                .orElseGet(() -> new PlannerService.Plan(p.fromName(), p.suggestions(), p.holidays(), template(p, lang), false));
    }

    /** AI-совет на странице парка: когда ехать, чтобы было меньше людей и лучше погода. */
    @GetMapping("/park/{parkId}")
    public PlannerService.ParkAdvice park(@PathVariable UUID parkId, @RequestParam(defaultValue = "ru") String lang) {
        PlannerService.ParkAdvice a = planner.parkAdvice(parkId, lang);
        String facts = a.days().stream().map(d -> d.date() + ": загруженность " + d.loadIndex() + "/100"
                + (d.weather() != null ? ", погода " + d.weather() : "")).collect(Collectors.joining("\n"));
        String langName = switch (lang) { case "en" -> "English"; case "zh" -> "Chinese"; case "kk" -> "Kazakh"; default -> "Russian"; };
        String system = "Ты — гид Qonaq. По данным о загруженности нацпарка и погоде дай совет в 2–3 предложениях: "
                + "в какой день ехать и почему, и как вести себя, чтобы не перегружать природу. Только факты из данных. Язык ответа: " + langName + ".";
        String prompt = "Парк: " + a.parkName() + ". Сегодня загруженность " + a.todayIndex() + "/100.\n" + facts;
        String key = "park:" + parkId + ":" + lang + ":" + LocalDate.now() + ":" + facts.hashCode();
        boolean ru = !"en".equals(lang) && !"zh".equals(lang);
        String tpl = a.bestDay() == null ? "" : ru
                ? "Лучший день в ближайшую неделю — " + day(a.bestDay().date(), true) + ": загруженность " + a.bestDay().loadIndex() + "/100"
                  + (a.bestDay().weather() != null ? ", " + a.bestDay().weather() : "") + ". Приезжайте до 10 утра и забирайте мусор с собой."
                : "Best day this week: " + day(a.bestDay().date(), false) + " (load " + a.bestDay().loadIndex() + "/100). Arrive before 10 am and take your trash with you.";
        return ai.write(key, system, prompt)
                .map(t -> new PlannerService.ParkAdvice(a.parkName(), a.todayIndex(), a.bestDay(), a.days(), t, true))
                .orElseGet(() -> new PlannerService.ParkAdvice(a.parkName(), a.todayIndex(), a.bestDay(), a.days(), tpl, false));
    }

    static String day(LocalDate d, boolean ru) {
        LocalDate t = LocalDate.now(ZoneId.of("Asia/Almaty"));
        if (d.equals(t)) return ru ? "сегодня" : "today";
        if (d.equals(t.plusDays(1))) return ru ? "завтра" : "tomorrow";
        return d.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", ru ? new java.util.Locale("ru") : java.util.Locale.ENGLISH));
    }

    private static String template(PlannerService.Plan p, String lang) {
        if (p.suggestions().isEmpty()) return "";
        PlannerService.Suggestion s = p.suggestions().get(0);
        boolean ru = !"en".equals(lang) && !"zh".equals(lang);
        String why = s.reasons().isEmpty() ? "" : (ru ? " Почему: " : " Why: ") + String.join(", ", s.reasons()) + ".";
        String hol = p.holidays().isEmpty() ? "" : (ru ? " Скоро праздник «" + p.holidays().get(0).name() + "» — " + p.holidays().get(0).what() + "."
                : " Coming up: " + p.holidays().get(0).name() + ".");
        return ru ? "Советуем дальше: " + s.name() + " — лучше всего " + day(s.bestDay(), true) + "." + why + hol
                : "Next we suggest " + s.name() + " " + day(s.bestDay(), false) + "." + why + hol;
    }
}
