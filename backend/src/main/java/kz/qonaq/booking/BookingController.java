package kz.qonaq.booking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import kz.qonaq.auth.Role;
import kz.qonaq.auth.User;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.auth.UserRepository;
import kz.qonaq.catalog.Experience;
import kz.qonaq.catalog.TourStop;
import kz.qonaq.catalog.TourStopRepository;
import kz.qonaq.common.ApiException;
import kz.qonaq.common.Lang;
import kz.qonaq.payment.PaymentRepository;
import kz.qonaq.payment.PaymentService;
import kz.qonaq.payment.Payout;
import kz.qonaq.rules.PhrasebookService;
import kz.qonaq.rules.RulesController;
import kz.qonaq.rules.TravelRule;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private final BookingService bookingService;
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final TourStopRepository stops;
    private final PhrasebookService phrasebook;
    private final RulesController rulesController;


    public record CreateBookingRequest(@NotNull UUID slotId, @Min(1) int guests) {
    }


    public record BookingDto(UUID id, UUID experienceId, String experienceTitle, String experienceType, String city, Instant startsAt, int guests, long amountTiyn, BookingStatus status, Instant expiresAt, String paymentStatus, UUID touristId, String touristName) {
    }

    @PostMapping
    public BookingDto create(@Valid @RequestBody CreateBookingRequest req, @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        UserPrincipal p = UserPrincipal.current();
        if (p.role() != Role.TOURIST) throw ApiException.badRequest("ONLY_TOURISTS", "Бронировать может только турист");
        if (!users.findById(p.id()).map(kz.qonaq.auth.User::isEmailVerified).orElse(false))
            throw ApiException.badRequest("EMAIL_NOT_VERIFIED", "Подтвердите почту — мы отправили код на email");
        Booking b = bookingService.create(p.id(), req.slotId(), req.guests(), idempotencyKey);
        return toDtoTx(b.getId());
    }

    /**
     * Турист видит свои брони; хозяин/гид — брони на свои впечатления
     */
    @GetMapping("/my")
    @Transactional(readOnly = true)
    public List<BookingDto> my() {
        UserPrincipal p = UserPrincipal.current();
        List<Booking> list = p.role() == Role.TOURIST ? bookings.findForTourist(p.id()) : bookings.findForHost(p.id());
        return list.stream().map(this::toDto).toList();
    }

    @PostMapping("/{id}/cancel")
    public BookingDto cancel(@PathVariable UUID id) {
        bookingService.cancel(UserPrincipal.current().id(), id);
        return toDtoTx(id);
    }


    public record CompleteResponse(UUID bookingId, long hostAmountTiyn, long commissionTiyn) {
    }

    @PostMapping("/{id}/complete")
    public CompleteResponse complete(@PathVariable UUID id) {
        Payout payout = bookingService.complete(UserPrincipal.current().id(), id);
        return new CompleteResponse(id, payout.getHostAmountTiyn(), payout.getCommissionTiyn());
    }

    // ---------- Офлайн-пакет ----------
    public record Bounds(double minLat, double minLng, double maxLat, double maxLng) {
    }


    public record StopDto(int orderNo, String title, double lat, double lng) {
    }


    public record OfflinePack(BookingDto booking, String meetingPoint, double lat, double lng, String hostName, String hostPhone, String includes, List<StopDto> route, Bounds mapBounds, List<PhrasebookService.Phrase> phrasebook, List<RulesController.RuleDto> keyRules, List<String> emergencyNumbers, Instant generatedAt) {
    }

    /**
     * Всё, что нужно без интернета. Только после оплаты (точный адрес скрыт до неё).
     */
    @GetMapping("/{id}/offline-pack")
    @Transactional(readOnly = true)
    public OfflinePack offlinePack(@PathVariable UUID id, @RequestParam(defaultValue = "en") String lang) {
        Booking b = bookings.findById(id).orElseThrow(() -> ApiException.notFound("Бронь"));
        if (!b.getTouristId().equals(UserPrincipal.current().id())) throw ApiException.forbidden();
        if (b.getStatus() != BookingStatus.CONFIRMED && b.getStatus() != BookingStatus.COMPLETED) {
            throw ApiException.conflict("NOT_PAID", "Офлайн-пакет доступен после оплаты");
        }
        Experience e = b.getSlot().getExperience();
        User host = e.getOwner();
        List<TourStop> tourStops = stops.findByExperienceIdOrderByOrderNoAsc(e.getId());
        List<StopDto> route = tourStops.stream().map(s -> new StopDto(s.getOrderNo(), Lang.pick(lang, s.getTitle(), s.getTitleEn()), s.getLat(), s.getLng())).toList();
        // Границы карты: точка встречи + все точки маршрута + отступ ~5 км
        List<double[]> pts = new ArrayList<>();
        pts.add(new double[] {e.getLat(), e.getLng()});
        tourStops.forEach(s -> pts.add(new double[] {s.getLat(), s.getLng()}));
        double pad = 0.05;
        Bounds bounds = new Bounds(pts.stream().mapToDouble(x -> x[0]).min().orElse(e.getLat()) - pad, pts.stream().mapToDouble(x -> x[1]).min().orElse(e.getLng()) - pad, pts.stream().mapToDouble(x -> x[0]).max().orElse(e.getLat()) + pad, pts.stream().mapToDouble(x -> x[1]).max().orElse(e.getLng()) + pad);
        List<RulesController.RuleDto> keyRules = rulesController.rules(null, lang).stream().filter(r -> r.category() == TravelRule.Category.LAW || r.category() == TravelRule.Category.TABLE).limit(8).toList();
        return new OfflinePack(toDto(b), e.getMeetingPoint(), e.getLat(), e.getLng(), host.getFullName(), host.getPhone(), e.getIncludes(), route, bounds, phrasebook.all(), keyRules, List.of("112 — единый номер экстренных служб", "102 — полиция", "103 — скорая помощь", "101 — пожарные"), Instant.now());
    }

    // ---------- helpers ----------
    /**
     * Без транзакции: бронь грузим сразу со слотом и впечатлением (join fetch), ленивых полей не трогаем
     */
    private BookingDto toDtoTx(UUID id) {
        return toDto(bookings.findDetailed(id).orElseThrow());
    }

    private BookingDto toDto(Booking b) {
        Experience e = b.getSlot().getExperience();
        String paymentStatus = payments.findByBookingId(b.getId()).map(x -> x.getStatus().name()).orElse(null);
        String touristName = users.findById(b.getTouristId()).map(User::getFullName).orElse(null);
        return new BookingDto(b.getId(), e.getId(), e.getTitle(), e.getType().name(), e.getCity(), b.getSlot().getStartsAt(), b.getGuests(), b.getAmountTiyn(), b.getStatus(), b.getExpiresAt(), paymentStatus, b.getTouristId(), touristName);
    }

    public BookingController(final BookingService bookingService, final BookingRepository bookings, final PaymentRepository payments, final UserRepository users, final TourStopRepository stops, final PhrasebookService phrasebook, final RulesController rulesController) {
        this.bookingService = bookingService;
        this.bookings = bookings;
        this.payments = payments;
        this.users = users;
        this.stops = stops;
        this.phrasebook = phrasebook;
        this.rulesController = rulesController;
    }
}
