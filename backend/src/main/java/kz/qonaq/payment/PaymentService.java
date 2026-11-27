package kz.qonaq.payment;

import kz.qonaq.booking.Booking;
import kz.qonaq.booking.BookingRepository;
import kz.qonaq.booking.BookingStatus;
import kz.qonaq.catalog.SlotRepository;
import kz.qonaq.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PaymentService.class);
    private final PaymentRepository payments;
    private final PaymentEventRepository events;
    private final PayoutRepository payouts;
    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final PaymentProvider provider;
    private final TransactionTemplate tx;
    private final int commissionPercent;

    public PaymentService(PaymentRepository payments, PaymentEventRepository events, PayoutRepository payouts, BookingRepository bookings, SlotRepository slots, PaymentProvider provider, PlatformTransactionManager txManager, @Value("${qonaq.commission-percent}") int commissionPercent) {
        this.payments = payments;
        this.events = events;
        this.payouts = payouts;
        this.bookings = bookings;
        this.slots = slots;
        this.provider = provider;
        this.tx = new TransactionTemplate(txManager);
        this.commissionPercent = commissionPercent;
    }


    public record PaymentDto(UUID id, UUID bookingId, PaymentMethod method, long amountTiyn, Long refundAmountTiyn, PaymentStatus status) {
        public static PaymentDto from(Payment p) {
            return new PaymentDto(p.getId(), p.getBookingId(), p.getMethod(), p.getAmountTiyn(), p.getRefundAmountTiyn(), p.getStatus());
        }
    }

    /**
     * Турист нажал "Оплатить".
     * Внешний вызов провайдера делаем ВНЕ транзакции, чтобы не держать блокировки в БД, пока ждём ответ.
     */
    public PaymentDto startPayment(UUID touristId, UUID bookingId, PaymentMethod method) {
        // 1. короткая транзакция: проверки + фиксируем способ оплаты
        Payment payment = tx.execute(status -> {
            Booking b = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Бронь"));
            if (!b.getTouristId().equals(touristId)) throw ApiException.forbidden();
            if (b.getStatus() != BookingStatus.PENDING) {
                throw ApiException.conflict("BOOKING_NOT_PENDING", "Бронь уже оплачена или отменена");
            }
            if (b.getExpiresAt().isBefore(Instant.now())) {
                throw ApiException.conflict("BOOKING_EXPIRED", "Время на оплату истекло, забронируйте снова");
            }
            Payment p = payments.findByBookingId(bookingId).orElseThrow(() -> ApiException.notFound("Платёж"));
            if (p.getProviderPaymentId() != null) return p; // повторное нажатие — не создаём второй платёж
            p.setMethod(method);
            return p;
        });
        if (payment.getProviderPaymentId() != null) return PaymentDto.from(payment);
        // 2. внешний вызов
        String providerId = provider.createPayment(payment);
        // 3. короткая транзакция: сохраняем ID провайдера
        return tx.execute(status -> {
            Payment p = payments.findById(payment.getId()).orElseThrow();
            p.setMethod(method);
            p.setProviderPaymentId(providerId);
            p.setUpdatedAt(Instant.now());
            return PaymentDto.from(p);
        });
    }

    /**
     * Результат оплаты от провайдера (webhook или мок).
     * Идемпотентно: повторный webhook по уже обработанному платежу ничего не меняет.
     */
    @Transactional
    public void handleProviderResult(String providerPaymentId, boolean success, String note) {
        Payment p = payments.findByProviderPaymentIdForUpdate(providerPaymentId).orElseThrow(() -> ApiException.notFound("Платёж"));
        if (p.getStatus() != PaymentStatus.PENDING) {
            log.info("Webhook повторно для {} (статус {}), пропускаем", providerPaymentId, p.getStatus());
            return;
        }
        Booking b = bookings.findByIdForUpdate(p.getBookingId()).orElseThrow();
        if (!success) {
            move(p, PaymentStatus.FAILED, note);
            cancelBookingAndReleaseSeats(b);
            return;
        }
        if (b.getStatus() != BookingStatus.PENDING) {
            // Бронь успела истечь, а деньги пришли — сразу возвращаем
            move(p, PaymentStatus.HELD, note);
            provider.refund(p, p.getAmountTiyn());
            p.setRefundAmountTiyn(p.getAmountTiyn());
            move(p, PaymentStatus.REFUNDED, "Оплата после истечения брони — автовозврат");
            return;
        }
        move(p, PaymentStatus.HELD, note);
        b.setStatusNow(BookingStatus.CONFIRMED);
    }

    /**
     * Встреча состоялась: деньги начисляются хозяину минус комиссия. Вызывается из BookingService в его транзакции.
     */
    public Payout releaseToHost(Booking b, UUID hostId) {
        Payment p = payments.findByBookingIdForUpdate(b.getId()).orElseThrow();
        move(p, PaymentStatus.RELEASED, "Встреча состоялась");
        long commission = p.getAmountTiyn() * commissionPercent / 100;
        Payout payout = new Payout();
        payout.setBookingId(b.getId());
        payout.setHostId(hostId);
        payout.setCommissionTiyn(commission);
        payout.setHostAmountTiyn(p.getAmountTiyn() - commission);
        return payouts.save(payout);
    }

    /**
     * Отмена туристом. percent = 100 или 50. Вызывается из BookingService в его транзакции.
     */
    public void refundOrExpire(Booking b, int percent) {
        Payment p = payments.findByBookingIdForUpdate(b.getId()).orElseThrow();
        if (p.getStatus() == PaymentStatus.PENDING) {
            move(p, PaymentStatus.EXPIRED, "Отменено до оплаты");
        } else if (p.getStatus() == PaymentStatus.HELD) {
            long refund = p.getAmountTiyn() * percent / 100;
            provider.refund(p, refund);
            p.setRefundAmountTiyn(refund);
            move(p, PaymentStatus.REFUNDED, "Возврат " + percent + "%");
        }
    }

    /**
     * Админ отметил выплату хозяину как проведённую
     */
    @Transactional
    public Payout markPaidOut(UUID payoutId) {
        Payout payout = payouts.findById(payoutId).orElseThrow(() -> ApiException.notFound("Выплата"));
        if (payout.getStatus() == Payout.Status.PAID) return payout;
        provider.payout(payout);
        payout.setStatus(Payout.Status.PAID);
        payout.setPaidAt(Instant.now());
        Payment p = payments.findByBookingIdForUpdate(payout.getBookingId()).orElseThrow();
        move(p, PaymentStatus.PAID_OUT, "Выплачено хозяину");
        return payout;
    }

    private void cancelBookingAndReleaseSeats(Booking b) {
        if (b.getStatus() == BookingStatus.PENDING) {
            b.setStatusNow(BookingStatus.CANCELLED);
            slots.releaseSeats(b.getSlot().getId(), b.getGuests());
        }
    }

    private void move(Payment p, PaymentStatus next, String note) {
        PaymentStatus prev = p.moveTo(next);
        events.save(new PaymentEvent(p.getId(), prev, next, note));
    }
}
