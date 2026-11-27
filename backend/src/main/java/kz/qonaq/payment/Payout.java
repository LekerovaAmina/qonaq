package kz.qonaq.payment;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Выплата хозяину/гиду после состоявшейся встречи.
 */
@Entity
@Table(name = "payouts")
public class Payout {

    public enum Status {
        PENDING, PAID;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false, unique = true)
    private UUID bookingId;
    @Column(name = "host_id", nullable = false)
    private UUID hostId;
    @Column(name = "host_amount_tiyn", nullable = false)
    private long hostAmountTiyn;
    @Column(name = "commission_tiyn", nullable = false)
    private long commissionTiyn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "paid_at")
    private Instant paidAt;

    public UUID getId() {
        return this.id;
    }

    public UUID getBookingId() {
        return this.bookingId;
    }

    public UUID getHostId() {
        return this.hostId;
    }

    public long getHostAmountTiyn() {
        return this.hostAmountTiyn;
    }

    public long getCommissionTiyn() {
        return this.commissionTiyn;
    }

    public Status getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getPaidAt() {
        return this.paidAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setBookingId(final UUID bookingId) {
        this.bookingId = bookingId;
    }

    public void setHostId(final UUID hostId) {
        this.hostId = hostId;
    }

    public void setHostAmountTiyn(final long hostAmountTiyn) {
        this.hostAmountTiyn = hostAmountTiyn;
    }

    public void setCommissionTiyn(final long commissionTiyn) {
        this.commissionTiyn = commissionTiyn;
    }

    public void setStatus(final Status status) {
        this.status = status;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setPaidAt(final Instant paidAt) {
        this.paidAt = paidAt;
    }
}
