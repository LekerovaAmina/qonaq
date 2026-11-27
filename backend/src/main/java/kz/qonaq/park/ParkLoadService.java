package kz.qonaq.park;

import kz.qonaq.booking.BookingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Индекс загруженности парка 0–100:
 * L = 100 × (0.5 × min(1, (B + C) / K) + 0.3 × T + 0.2 × S)
 *  B — гости оплаченных туров в парк сегодня
 *  C — чек-ины за последние 2 часа × коэффициент охвата
 *  K — комфортная вместимость
 *  T — пробки из 2ГИС (0..1); если данных нет, вес 0.3 делится между остальными
 *  S — сезонность (0..1)
 */
@Service
public class ParkLoadService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ParkLoadService.class);
    private static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");
    /**
     * Фиксированные праздники РК (месяц, день) — для сезонности
     */
    private static final Set<MonthDay> HOLIDAYS = Set.of(MonthDay.of(1, 1), MonthDay.of(1, 2), MonthDay.of(3, 8), MonthDay.of(3, 21), MonthDay.of(3, 22), MonthDay.of(3, 23), MonthDay.of(5, 1), MonthDay.of(5, 7), MonthDay.of(5, 9), MonthDay.of(7, 6), MonthDay.of(8, 30), MonthDay.of(10, 25), MonthDay.of(12, 16));
    private final ParkRepository parks;
    private final ParkCheckinRepository checkins;
    private final ParkLoadSnapshotRepository snapshots;
    private final BookingRepository bookings;
    private final TwoGisClient twoGis;
    @Value("${qonaq.park.checkin-coverage-factor}")
    private double coverageFactor;


    public record DayForecast(LocalDate date, int loadIndex, String level) {
    }

    /**
     * Раз в 15 минут пересчитываем индекс для всех парков. Внешний вызов 2ГИС — вне транзакции.
     */
    @Scheduled(fixedRateString = "${qonaq.park.refresh-ms}", initialDelay = 10000)
    public void refreshAll() {
        for (Park p : parks.findAll()) {
            try {
                snapshots.save(calculateNow(p));
            } catch (Exception e) {
                log.warn("Не удалось посчитать загруженность {}: {}", p.getNameRu(), e.getMessage());
            }
        }
    }

    public ParkLoadSnapshot latestOrCalculate(Park p) {
        Optional<ParkLoadSnapshot> last = snapshots.findFirstByParkIdOrderByCalculatedAtDesc(p.getId());
        if (last.isPresent() && last.get().getCalculatedAt().isAfter(Instant.now().minus(Duration.ofMinutes(30)))) {
            return last.get();
        }
        return snapshots.save(calculateNow(p));
    }

    public ParkLoadSnapshot calculateNow(Park p) {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ALMATY);
        long b = guestsOn(p, today);
        long c = checkins.countByParkIdAndCheckedInAtAfter(p.getId(), now.minus(Duration.ofHours(2)));
        Optional<Double> t = twoGis.trafficFactor(p.getRouteOriginLat(), p.getRouteOriginLng(), p.getLat(), p.getLng());
        int index = index(b + c * coverageFactor, p.getComfortCapacity(), t.orElse(null), seasonality(today));
        ParkLoadSnapshot s = new ParkLoadSnapshot();
        s.setParkId(p.getId());
        s.setLoadIndex(index);
        s.setTrafficFactor(t.orElse(null));
        s.setBookingsCount(b);
        s.setCheckinsCount(c);
        s.setCalculatedAt(now);
        return s;
    }

    /**
     * Прогноз на 7 дней: пробок и чек-инов в будущем нет, считаем по броням и сезонности.
     */
    public List<DayForecast> forecast(Park p) {
        List<DayForecast> out = new ArrayList<>();
        LocalDate today = LocalDate.now(ALMATY);
        for (int d = 1; d <= 7; d++) {
            LocalDate day = today.plusDays(d);
            int idx = index(guestsOn(p, day), p.getComfortCapacity(), null, seasonality(day));
            out.add(new DayForecast(day, idx, level(idx)));
        }
        return out;
    }

    public Optional<Park> find(java.util.UUID id) {
        return parks.findById(id);
    }

    /** Индекс загруженности парка на сегодня и 7 дней вперёд (для AI-планировщика). */
    public java.util.Map<LocalDate, Integer> indexByDay(java.util.UUID parkId) {
        java.util.Map<LocalDate, Integer> out = new java.util.HashMap<>();
        parks.findById(parkId).ifPresent(p -> {
            out.put(LocalDate.now(ALMATY), latestOrCalculate(p).getLoadIndex());
            for (DayForecast f : forecast(p)) out.put(f.date(), f.loadIndex());
        });
        return out;
    }

    public static String level(int index) {
        if (index < 40) return "LOW";
        if (index < 70) return "MEDIUM";
        return "HIGH";
    }

    static int index(double people, int capacity, Double traffic, double season) {
        double crowd = Math.min(1.0, people / Math.max(1, capacity));
        double value;
        if (traffic != null) {
            value = 0.5 * crowd + 0.3 * traffic + 0.2 * season;
        } else {
            // Нет данных о пробках: веса 0.5 и 0.2 нормируем до суммы 1
            value = (0.5 * crowd + 0.2 * season) / 0.7;
        }
        return (int) Math.round(Math.max(0, Math.min(1, value)) * 100);
    }

    static double seasonality(LocalDate day) {
        boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY || HOLIDAYS.contains(MonthDay.from(day));
        int m = day.getMonthValue();
        boolean summer = m >= 6 && m <= 9;
        boolean winter = m == 12 || m <= 2;
        if (summer) return weekend ? 1.0 : 0.5;
        if (winter) return weekend ? 0.3 : 0.2;
        return weekend ? 0.6 : 0.3;
    }

    private long guestsOn(Park p, LocalDate day) {
        Instant from = day.atStartOfDay(ALMATY).toInstant();
        Instant to = day.plusDays(1).atStartOfDay(ALMATY).toInstant();
        return bookings.countGuestsToPark(p.getId(), from, to);
    }

    public ParkLoadService(final ParkRepository parks, final ParkCheckinRepository checkins, final ParkLoadSnapshotRepository snapshots, final BookingRepository bookings, final TwoGisClient twoGis) {
        this.parks = parks;
        this.checkins = checkins;
        this.snapshots = snapshots;
        this.bookings = bookings;
        this.twoGis = twoGis;
    }
}
