package kz.qonaq.review;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import kz.qonaq.auth.User;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.auth.UserRepository;
import kz.qonaq.booking.Booking;
import kz.qonaq.booking.BookingRepository;
import kz.qonaq.booking.BookingStatus;
import kz.qonaq.catalog.Experience;
import kz.qonaq.common.ApiException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewRepository reviews;
    private final BookingRepository bookings;
    private final UserRepository users;


    public record CreateReviewRequest(@NotNull UUID bookingId, @Min(1) @Max(5) int rating, String text) {
    }


    public record ReviewDto(UUID id, int rating, String text, String authorName, Instant createdAt) {
    }

    /**
     * Отзыв после завершённой брони. Турист оценивает хозяина и впечатление, хозяин — туриста.
     */
    @PostMapping("/reviews")
    @Transactional
    public ReviewDto create(@Valid @RequestBody CreateReviewRequest req) {
        UUID me = UserPrincipal.current().id();
        Booking b = bookings.findById(req.bookingId()).orElseThrow(() -> ApiException.notFound("Бронь"));
        if (b.getStatus() != BookingStatus.COMPLETED) {
            throw ApiException.conflict("NOT_COMPLETED", "Отзыв можно оставить после встречи");
        }
        Experience e = b.getSlot().getExperience();
        UUID hostId = e.getOwner().getId();
        UUID target;
        if (me.equals(b.getTouristId())) target = hostId;
         else if (me.equals(hostId)) target = b.getTouristId();
         else throw ApiException.forbidden();
        if (reviews.existsByBookingIdAndAuthorId(b.getId(), me)) {
            throw ApiException.conflict("ALREADY_REVIEWED", "Вы уже оставили отзыв");
        }
        Review r = new Review();
        r.setBookingId(b.getId());
        r.setExperienceId(e.getId());
        r.setAuthorId(me);
        r.setTargetUserId(target);
        r.setRating(req.rating());
        r.setText(req.text());
        reviews.save(r);
        // Рейтинг впечатления считаем только по отзывам туристов
        if (target.equals(hostId)) {
            double sum = (e.getRatingAvg() == null ? 0 : e.getRatingAvg() * e.getRatingCount()) + req.rating();
            e.setRatingCount(e.getRatingCount() + 1);
            e.setRatingAvg(Math.round(sum / e.getRatingCount() * 10) / 10.0);
        }
        String author = users.findById(me).map(User::getFullName).orElse("");
        return new ReviewDto(r.getId(), r.getRating(), r.getText(), author, r.getCreatedAt());
    }

    @GetMapping("/experiences/{id}/reviews")
    @Transactional(readOnly = true)
    public List<ReviewDto> forExperience(@PathVariable UUID id) {
        return reviews.findByExperienceIdOrderByCreatedAtDesc(id).stream().filter(r -> !r.isHidden() && !r.getAuthorId().equals(r.getTargetUserId())).map(r -> new ReviewDto(r.getId(), r.getRating(), r.getText(), users.findById(r.getAuthorId()).map(User::getFullName).orElse(""), r.getCreatedAt())).toList();
    }

    public ReviewController(final ReviewRepository reviews, final BookingRepository bookings, final UserRepository users) {
        this.reviews = reviews;
        this.bookings = bookings;
        this.users = users;
    }
}
