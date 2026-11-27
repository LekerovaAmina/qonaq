package kz.qonaq.planner;

import kz.qonaq.common.Lang;
import kz.qonaq.explore.City;
import kz.qonaq.explore.Place;
import kz.qonaq.explore.PlaceRepository;
import kz.qonaq.explore.PlaceType;
import kz.qonaq.park.ParkLoadService;
import kz.qonaq.park.TwoGisClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * AI-планировщик «Куда дальше».
 * Для каждого места на ближайшие 3 дня считаем оценку 0..100 из сигналов:
 *  погода (Open-Meteo), загруженность (парки — наш индекс; города — каникулы, выходные,
 *  праздники и пробки 2ГИС), праздники (бонус: увидеть национальный дух), расстояние от текущего места.
 */
@Service
public class PlannerService {
    private static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");
    private static final UUID ASTANA = UUID.fromString("00000000-0000-0000-0001-000000000002");

    private final PlaceRepository places;
    private final ParkLoadService parkLoad;
    private final WeatherClient weather;
    private final TwoGisClient twoGis;

    public PlannerService(PlaceRepository places, ParkLoadService parkLoad, WeatherClient weather, TwoGisClient twoGis) {
        this.places = places;
        this.parkLoad = parkLoad;
        this.weather = weather;
        this.twoGis = twoGis;
    }

    public record Suggestion(UUID placeId, String name, PlaceType type, String cityName, String photoQuery,
                             LocalDate bestDay, int score, int crowdIndex, String weather, int distanceKm,
                             List<String> reasons, String holiday) {}
    public record HolidayDto(String name, String what, LocalDate date, long inDays, String where) {}
    public record Plan(String fromName, List<Suggestion> suggestions, List<HolidayDto> holidays, String aiText, boolean aiUsed) {}

    @Transactional(readOnly = true)
    public Plan compute(UUID fromPlaceId, String lang) {
        List<Place> all = places.findAll();
        Place from = fromPlaceId == null ? null : all.stream().filter(p -> p.getId().equals(fromPlaceId)).findFirst().orElse(null);
        double oLat = from != null ? from.getLat() : 43.238, oLng = from != null ? from.getLng() : 76.945; // по умолчанию Алматы
        LocalDate today = LocalDate.now(ALMATY);
        boolean ru = !"en".equals(lang) && !"zh".equals(lang);

        Map<UUID, Map<LocalDate, Integer>> parkCache = new HashMap<>();
        Map<UUID, Double> cityTraffic = new HashMap<>();
        List<Suggestion> out = new ArrayList<>();
        for (Place p : all) {
            if (from != null && p.getId().equals(from.getId())) continue;
            int km = (int) Math.round(haversine(oLat, oLng, p.getLat(), p.getLng()));
            if (km > 900) continue; // дальше дня пути — не советуем «следующей точкой»
            Map<LocalDate, WeatherClient.DayWeather> w = weather.forecast(p.getLat(), p.getLng());
            Suggestion best = null;
            for (int d = 0; d < 3; d++) {
                LocalDate day = today.plusDays(d);
                List<String> reasons = new ArrayList<>();
                // 1. Загруженность
                int crowd;
                if (p.getParkId() != null) {
                    crowd = parkCache.computeIfAbsent(p.getParkId(), parkLoad::indexByDay).getOrDefault(day, 50);
                } else if (p.getType() == PlaceType.NATURE) {
                    crowd = natureCrowd(day);
                } else {
                    City c = p.getCity();
                    Double traffic = c == null ? null : cityTraffic.computeIfAbsent(c.getId(), id -> twoGis
                            .trafficFactor(c.getLat(), c.getLng(), c.getLat() + 0.04, c.getLng() + 0.04).orElse(-1.0));
                    crowd = cityCrowd(day, traffic != null && traffic >= 0 ? traffic : null, c != null && ASTANA.equals(c.getId()));
                }
                double crowdScore = 100 - crowd;
                if (crowd < 40) reasons.add(ru ? "мало людей (" + crowd + "/100)" : "few people (" + crowd + "/100)");
                else if (crowd >= 70) reasons.add(ru ? "много людей (" + crowd + "/100)" : "crowded (" + crowd + "/100)");
                if (p.getType() != PlaceType.NATURE && KzCalendar.schoolHolidays(day))
                    reasons.add(ru ? "каникулы: жители разъехались, в городе свободнее" : "school holidays: locals are away, the city is calmer");

                // 2. Погода (на природе важнее, чем в городе)
                WeatherClient.DayWeather dw = w.get(day);
                double weatherScore = 60;
                if (dw != null) {
                    weatherScore = 100 - dw.rainChance();
                    if (dw.tMax() < -10 || dw.tMax() > 36) weatherScore -= 30;
                    if (p.getType() == PlaceType.NATURE && dw.rainChance() < 30 && dw.tMax() > 0)
                        reasons.add(ru ? "хорошая погода " + dw.shortRu() : "good weather " + Math.round(dw.tMax()) + "°");
                    if (p.getType() == PlaceType.NATURE && dw.rainChance() >= 60)
                        reasons.add(ru ? "на природе дождь — лучше в другой день" : "rain expected in nature");
                }
                double wWeight = p.getType() == PlaceType.NATURE ? 0.45 : 0.15;

                // 3. Праздник — шанс увидеть национальный дух
                String holiday = null;
                double holidayBonus = 0;
                for (KzCalendar.Holiday h : KzCalendar.on(day)) {
                    boolean here = h.cityKey() == null || (h.cityKey().equals("ASTANA") && p.getCity() != null && ASTANA.equals(p.getCity().getId()));
                    if (here && p.getType() != PlaceType.NATURE) {
                        holiday = Lang.pick(lang, h.nameRu(), h.nameEn());
                        holidayBonus = 20;
                        reasons.add(ru ? "праздник «" + h.nameRu() + "»: " + h.whatRu() : h.nameEn() + ": " + h.whatEn());
                    }
                }

                // 4. Расстояние: близкое удобнее, но не штрафуем сильно
                double distScore = Math.max(0, 100 - km / 6.0);
                if (km <= 150) reasons.add(ru ? km + " км — можно поехать сегодня" : km + " km — doable today");

                int score = (int) Math.round(Math.min(100, (1 - wWeight - 0.25) * crowdScore + wWeight * weatherScore + 0.25 * distScore + holidayBonus));
                if (best == null || score > best.score()) {
                    String cityName = p.getCity() != null ? Lang.pick(lang, p.getCity().getNameRu(), p.getCity().getNameEn()) : p.getRegion();
                    best = new Suggestion(p.getId(), Lang.pick(lang, p.getNameRu(), p.getNameEn(), p.getNameZh()), p.getType(), cityName,
                            p.getPhotoQuery() != null ? p.getPhotoQuery() : p.getNameRu(), day, score, crowd,
                            dw != null ? dw.shortRu() : null, km, reasons, holiday);
                }
            }
            if (best != null) out.add(best);
        }
        out.sort(Comparator.comparingInt(Suggestion::score).reversed());
        List<Suggestion> top = out.subList(0, Math.min(5, out.size()));

        List<HolidayDto> hol = KzCalendar.upcoming(today, 60).stream().map(u -> new HolidayDto(
                Lang.pick(lang, u.holiday().nameRu(), u.holiday().nameEn()), Lang.pick(lang, u.holiday().whatRu(), u.holiday().whatEn()),
                u.date(), u.inDays(), u.holiday().cityKey() == null ? (ru ? "по всей стране" : "nationwide") : (ru ? "Астана" : "Astana"))).toList();
        String fromName = from == null ? null : Lang.pick(lang, from.getNameRu(), from.getNameEn(), from.getNameZh());
        return new Plan(fromName, new ArrayList<>(top), hol, null, false);
    }

    public record ParkDay(LocalDate date, int loadIndex, String weather, int score) {}
    public record ParkAdvice(String parkName, int todayIndex, ParkDay bestDay, List<ParkDay> days, String aiText, boolean aiUsed) {}

    /** AI-совет по парку: в какой из ближайших 7 дней ехать (людность + погода). */
    @Transactional(readOnly = true)
    public ParkAdvice parkAdvice(UUID parkId, String lang) {
        kz.qonaq.park.Park p = parkLoad.find(parkId).orElse(null);
        Map<LocalDate, Integer> idx = parkLoad.indexByDay(parkId);
        Map<LocalDate, WeatherClient.DayWeather> w = p == null ? Map.of() : weather.forecast(p.getLat(), p.getLng());
        LocalDate today = LocalDate.now(ALMATY);
        List<ParkDay> days = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            LocalDate day = today.plusDays(d);
            int li = idx.getOrDefault(day, 50);
            WeatherClient.DayWeather dw = w.get(day);
            int ws = dw == null ? 60 : 100 - dw.rainChance() - ((dw.tMax() < -10 || dw.tMax() > 36) ? 30 : 0);
            days.add(new ParkDay(day, li, dw != null ? dw.shortRu() : null, (int) Math.round(0.6 * (100 - li) + 0.4 * ws)));
        }
        ParkDay best = days.stream().max(Comparator.comparingInt(ParkDay::score)).orElse(null);
        String name = p == null ? "" : Lang.pick(lang, p.getNameRu(), p.getNameEn());
        return new ParkAdvice(name, idx.getOrDefault(today, 50), best, days, null, false);
    }

    /** Загруженность города 0..100 по косвенным признакам. */
    static int cityCrowd(LocalDate d, Double traffic, boolean capital) {
        double v = 55;
        if (KzCalendar.schoolHolidays(d)) v -= 20;            // семьи уезжают из города
        if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) v -= 10; // жители на природе
        if (!KzCalendar.on(d).isEmpty()) v += 15;              // гуляния на площадях
        if (capital && d.getMonthValue() == 7 && d.getDayOfMonth() == 6) v += 15;
        if (traffic != null) v = 0.6 * v + 40 * traffic;       // пробки 2ГИС, если есть ключ
        return (int) Math.round(Math.max(5, Math.min(95, v)));
    }

    /** Природа без датчиков: в выходные и летом туда едут жители. */
    static int natureCrowd(LocalDate d) {
        boolean weekend = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY || !KzCalendar.on(d).isEmpty();
        int m = d.getMonthValue();
        int base = (m >= 6 && m <= 9) ? 55 : (m == 12 || m <= 2) ? 20 : 35;
        return Math.min(95, base + (weekend ? 25 : 0) + (KzCalendar.schoolHolidays(d) ? 10 : 0));
    }

    static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371, dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(a));
    }
}
