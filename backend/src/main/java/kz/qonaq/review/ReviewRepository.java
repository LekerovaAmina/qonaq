package kz.qonaq.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    boolean existsByBookingIdAndAuthorId(UUID bookingId, UUID authorId);

    List<Review> findByExperienceIdOrderByCreatedAtDesc(UUID experienceId);
}
