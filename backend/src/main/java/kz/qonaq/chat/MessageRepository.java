package kz.qonaq.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);

    List<Message> findByBookingIdAndCreatedAtAfterOrderByCreatedAtAsc(UUID bookingId, Instant after);
}
