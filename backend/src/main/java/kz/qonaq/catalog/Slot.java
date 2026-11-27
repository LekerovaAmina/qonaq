package kz.qonaq.catalog;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Конкретная дата и время с количеством мест. seats_left >= 0 гарантирует CHECK в БД.
 */
@Entity
@Table(name = "slots")
public class Slot {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "experience_id")
    private Experience experience;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(name = "seats_total", nullable = false)
    private int seatsTotal;
    @Column(name = "seats_left", nullable = false)
    private int seatsLeft;

    public UUID getId() {
        return this.id;
    }

    public Experience getExperience() {
        return this.experience;
    }

    public Instant getStartsAt() {
        return this.startsAt;
    }

    public int getSeatsTotal() {
        return this.seatsTotal;
    }

    public int getSeatsLeft() {
        return this.seatsLeft;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setExperience(final Experience experience) {
        this.experience = experience;
    }

    public void setStartsAt(final Instant startsAt) {
        this.startsAt = startsAt;
    }

    public void setSeatsTotal(final int seatsTotal) {
        this.seatsTotal = seatsTotal;
    }

    public void setSeatsLeft(final int seatsLeft) {
        this.seatsLeft = seatsLeft;
    }
}
