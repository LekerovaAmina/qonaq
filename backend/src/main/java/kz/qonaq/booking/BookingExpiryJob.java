package kz.qonaq.booking;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.UUID;

/**
 * Раз в минуту отменяет неоплаченные брони и возвращает места.
 */
@Component
public class BookingExpiryJob {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BookingExpiryJob.class);
    private final BookingRepository bookings;
    private final BookingService bookingService;

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void run() {
        for (UUID id : bookings.findExpiredPendingIds(Instant.now())) {
            try {
                // Вызов через другой бин → @Transactional работает (не self-invocation)
                bookingService.expireOne(id);
            } catch (Exception e) {
                log.warn("Не удалось завершить истёкшую бронь {}: {}", id, e.getMessage());
            }
        }
    }

    public BookingExpiryJob(final BookingRepository bookings, final BookingService bookingService) {
        this.bookings = bookings;
        this.bookingService = bookingService;
    }
}
