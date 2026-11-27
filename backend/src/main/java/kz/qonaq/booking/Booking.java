package kz.qonaq.booking;

import jakarta.persistence.*;
import kz.qonaq.catalog.Slot;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id")
    private Slot slot;
    @Column(name = "tourist_id", nullable = false)
    private UUID touristId;
    @Column(nullable = false)
    private int guests;
    @Column(name = "amount_tiyn", nullable = false)
    private long amountTiyn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;
    /**
     * До этого момента нужно оплатить, иначе места вернутся в слот
     */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public void setStatusNow(BookingStatus s) {
        this.status = s;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return this.id;
    }

    public Slot getSlot() {
        return this.slot;
    }

    public UUID getTouristId() {
        return this.touristId;
    }

    public int getGuests() {
        return this.guests;
    }

    public long getAmountTiyn() {
        return this.amountTiyn;
    }

    public BookingStatus getStatus() {
        return this.status;
    }

    /**
     * До этого момента нужно оплатить, иначе места вернутся в слот
     */
    public Instant getExpiresAt() {
        return this.expiresAt;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setSlot(final Slot slot) {
        this.slot = slot;
    }

    public void setTouristId(final UUID touristId) {
        this.touristId = touristId;
    }

    public void setGuests(final int guests) {
        this.guests = guests;
    }

    public void setAmountTiyn(final long amountTiyn) {
        this.amountTiyn = amountTiyn;
    }

    public void setStatus(final BookingStatus status) {
        this.status = status;
    }

    /**
     * До этого момента нужно оплатить, иначе места вернутся в слот
     */
    public void setExpiresAt(final Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(final Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
