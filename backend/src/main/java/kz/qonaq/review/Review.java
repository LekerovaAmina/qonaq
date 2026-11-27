package kz.qonaq.review;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews")
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private boolean hidden;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "experience_id", nullable = false)
    private UUID experienceId;
    @Column(name = "author_id", nullable = false)
    private UUID authorId;
    @Column(name = "target_user_id", nullable = false)
    private UUID targetUserId;
    @Column(nullable = false)
    private int rating;
    private String text;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return this.id;
    }

    public UUID getBookingId() {
        return this.bookingId;
    }

    public UUID getExperienceId() {
        return this.experienceId;
    }

    public UUID getAuthorId() {
        return this.authorId;
    }

    public UUID getTargetUserId() {
        return this.targetUserId;
    }

    public int getRating() {
        return this.rating;
    }

    public String getText() {
        return this.text;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setBookingId(final UUID bookingId) {
        this.bookingId = bookingId;
    }

    public void setExperienceId(final UUID experienceId) {
        this.experienceId = experienceId;
    }

    public void setAuthorId(final UUID authorId) {
        this.authorId = authorId;
    }

    public void setTargetUserId(final UUID targetUserId) {
        this.targetUserId = targetUserId;
    }

    public void setRating(final int rating) {
        this.rating = rating;
    }

    public void setText(final String text) {
        this.text = text;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean h) { this.hidden = h; }
}
