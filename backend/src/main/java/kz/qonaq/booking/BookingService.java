package kz.qonaq.booking;

import kz.qonaq.catalog.Slot;
import kz.qonaq.catalog.SlotRepository;
import kz.qonaq.common.ApiException;
import kz.qonaq.payment.Payment;
import kz.qonaq.payment.PaymentRepository;
import kz.qonaq.payment.PaymentService;
import kz.qonaq.payment.Payout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class BookingService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BookingService.class);
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final PaymentService paymentService;
    @Value("${qonaq.booking-hold-minutes}")
    private int holdMinutes;

    /**
     * Создание брони — ОДНА транзакция:
     * 1) атомарно занимаем места, 2) создаём бронь, 3) создаём платёж в статусе PENDING.
     * Любая ошибка → ROLLBACK, места возвращаются автоматически.
     */
    @Transactional
    public Booking create(UUID touristId, UUID slotId, int guests, String idempotencyKey) {
        // Повтор того же запроса (двойной клик, пропала сеть) — возвращаем уже созданную бронь
        if (idempotencyKey != null) {
            var existing = payments.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                Booking b = bookings.findById(existing.get().getBookingId()).orElseThrow();
                if (!b.getTouristId().equals(touristId)) throw ApiException.forbidden();
                return b;
            }
        }
        if (guests < 1) throw ApiException.badRequest("BAD_GUESTS", "Минимум 1 гость");
        // 1. проверка и списание мест одним UPDATE
        int updated = slots.reserveSeats(slotId, guests, Instant.now());
        if (updated == 0) {
            if (!slots.existsById(slotId)) throw ApiException.notFound("Слот");
            throw ApiException.conflict("NO_SEATS", "Свободных мест не хватает");
        }
        Slot slot = slots.findById(slotId).orElseThrow();
        long amount = slot.getExperience().getPricePerGuestTiyn() * guests;
        // 2. бронь
        Booking b = new Booking();
        b.setSlot(slot);
        b.setTouristId(touristId);
        b.setGuests(guests);
        b.setAmountTiyn(amount);
        b.setExpiresAt(Instant.now().plus(Duration.ofMinutes(holdMinutes)));
        bookings.save(b);
        // 3. платёж
        Payment p = new Payment();
        p.setBookingId(b.getId());
        p.setAmountTiyn(amount);
        p.setIdempotencyKey(idempotencyKey);
        payments.save(p);
        return b;
    }

    /**
     * Отмена туристом: до оплаты — бесплатно; после — 100% за 48+ часов, иначе 50%.
     */
    @Transactional
    public Booking cancel(UUID touristId, UUID bookingId) {
        Booking b = bookings.findByIdForUpdate(bookingId).orElseThrow(() -> ApiException.notFound("Бронь"));
        if (!b.getTouristId().equals(touristId)) throw ApiException.forbidden();
        if (b.getStatus() != BookingStatus.PENDING && b.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("CANNOT_CANCEL", "Эту бронь уже нельзя отменить");
        }
        boolean early = Duration.between(Instant.now(), b.getSlot().getStartsAt()).toHours() >= 48;
        paymentService.refundOrExpire(b, early ? 100 : 50);
        b.setStatusNow(BookingStatus.CANCELLED);
        slots.releaseSeats(b.getSlot().getId(), b.getGuests());
        return b;
    }

    /**
     * Хозяин/гид отмечает, что встреча состоялась → деньги к выплате.
     */
    @Transactional
    public Payout complete(UUID hostId, UUID bookingId) {
        Booking b = bookings.findByIdForUpdate(bookingId).orElseThrow(() -> ApiException.notFound("Бронь"));
        UUID ownerId = b.getSlot().getExperience().getOwner().getId();
        if (!ownerId.equals(hostId)) throw ApiException.forbidden();
        if (b.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("NOT_CONFIRMED", "Завершить можно только оплаченную бронь");
        }
        if (b.getSlot().getStartsAt().isAfter(Instant.now())) {
            throw ApiException.conflict("TOO_EARLY", "Встреча ещё не началась");
        }
        b.setStatusNow(BookingStatus.COMPLETED);
        return paymentService.releaseToHost(b, hostId);
    }

    /**
     * Истечение 15 минут: каждая бронь — своя короткая транзакция (вызывается из BookingExpiryJob).
     */
    @Transactional
    public void expireOne(UUID bookingId) {
        Booking b = bookings.findByIdForUpdate(bookingId).orElse(null);
        if (b == null || b.getStatus() != BookingStatus.PENDING || b.getExpiresAt().isAfter(Instant.now())) return;
        paymentService.refundOrExpire(b, 100);
        b.setStatusNow(BookingStatus.CANCELLED);
        slots.releaseSeats(b.getSlot().getId(), b.getGuests());
        log.info("Бронь {} истекла, {} мест вернулись в слот", b.getId(), b.getGuests());
    }

    public BookingService(final SlotRepository slots, final BookingRepository bookings, final PaymentRepository payments, final PaymentService paymentService) {
        this.slots = slots;
        this.bookings = bookings;
        this.payments = payments;
        this.paymentService = paymentService;
    }
}
