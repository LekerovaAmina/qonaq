package kz.qonaq.park;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "park_load_snapshots")
public class ParkLoadSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "park_id", nullable = false)
    private UUID parkId;
    /**
     * Индекс 0–100
     */
    @Column(name = "load_index", nullable = false)
    private int loadIndex;
    /**
     * Пробки 0..1 или null, если 2ГИС не ответил
     */
    @Column(name = "traffic_factor")
    private Double trafficFactor;
    @Column(name = "bookings_count", nullable = false)
    private long bookingsCount;
    @Column(name = "checkins_count", nullable = false)
    private long checkinsCount;
    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    public UUID getId() {
        return this.id;
    }

    public UUID getParkId() {
        return this.parkId;
    }

    /**
     * Индекс 0–100
     */
    public int getLoadIndex() {
        return this.loadIndex;
    }

    /**
     * Пробки 0..1 или null, если 2ГИС не ответил
     */
    public Double getTrafficFactor() {
        return this.trafficFactor;
    }

    public long getBookingsCount() {
        return this.bookingsCount;
    }

    public long getCheckinsCount() {
        return this.checkinsCount;
    }

    public Instant getCalculatedAt() {
        return this.calculatedAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setParkId(final UUID parkId) {
        this.parkId = parkId;
    }

    /**
     * Индекс 0–100
     */
    public void setLoadIndex(final int loadIndex) {
        this.loadIndex = loadIndex;
    }

    /**
     * Пробки 0..1 или null, если 2ГИС не ответил
     */
    public void setTrafficFactor(final Double trafficFactor) {
        this.trafficFactor = trafficFactor;
    }

    public void setBookingsCount(final long bookingsCount) {
        this.bookingsCount = bookingsCount;
    }

    public void setCheckinsCount(final long checkinsCount) {
        this.checkinsCount = checkinsCount;
    }

    public void setCalculatedAt(final Instant calculatedAt) {
        this.calculatedAt = calculatedAt;
    }
}
