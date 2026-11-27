package kz.qonaq.booking;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @Query("""
            select b from Booking b join fetch b.slot s join fetch s.experience e
            where b.touristId = :touristId order by s.startsAt desc
            """)
    List<Booking> findForTourist(@Param("touristId") UUID touristId);

    @Query("""
            select b from Booking b join fetch b.slot s join fetch s.experience e
            where e.owner.id = :hostId and b.status <> kz.qonaq.booking.BookingStatus.CANCELLED
            order by s.startsAt asc
            """)
    List<Booking> findForHost(@Param("hostId") UUID hostId);

    @Query("select b from Booking b join fetch b.slot s join fetch s.experience e where b.id = :id")
    Optional<Booking> findDetailed(@Param("id") UUID id);

    /** Блокируем строку брони на время изменения статуса */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);

    @Query("select b.id from Booking b where b.status = kz.qonaq.booking.BookingStatus.PENDING and b.expiresAt < :now")
    List<UUID> findExpiredPendingIds(@Param("now") Instant now);

    /** Сколько людей едет в парк в заданный интервал (оплаченные туры) — для индекса загруженности */
    @Query("""
            select coalesce(sum(b.guests), 0) from Booking b join b.slot s join s.experience e
            where e.parkId = :parkId
              and b.status in (kz.qonaq.booking.BookingStatus.CONFIRMED, kz.qonaq.booking.BookingStatus.COMPLETED)
              and s.startsAt >= :from and s.startsAt < :to
            """)
    long countGuestsToPark(@Param("parkId") UUID parkId, @Param("from") Instant from, @Param("to") Instant to);
}
