package kz.qonaq.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SlotRepository extends JpaRepository<Slot, UUID> {

    List<Slot> findByExperienceIdAndStartsAtAfterOrderByStartsAtAsc(UUID experienceId, Instant after);

    boolean existsByExperienceIdAndStartsAtAfter(UUID experienceId, Instant after);

    /**
     * Атомарно занимаем места: проверка и списание в ОДНОМ запросе.
     * PostgreSQL блокирует строку на время UPDATE, поэтому два туриста не купят последнее место.
     * Возвращает 1 — места наши, 0 — мест не хватило.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Slot s set s.seatsLeft = s.seatsLeft - :guests where s.id = :id and s.seatsLeft >= :guests and s.startsAt > :now")
    int reserveSeats(@Param("id") UUID id, @Param("guests") int guests, @Param("now") Instant now);

    /** Вернуть места (отмена, истечение 15 минут). Без clear, чтобы не "отцепить" брони и платежи в той же транзакции. */
    @Modifying(flushAutomatically = true)
    @Query("update Slot s set s.seatsLeft = s.seatsLeft + :guests where s.id = :id")
    int releaseSeats(@Param("id") UUID id, @Param("guests") int guests);
}
