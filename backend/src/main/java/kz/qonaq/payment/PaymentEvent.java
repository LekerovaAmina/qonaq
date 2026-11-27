package kz.qonaq.payment;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * История переходов платежа — для разбора споров.
 */
@Entity
@Table(name = "payment_events")
public class PaymentEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    private PaymentStatus fromStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false)
    private PaymentStatus toStatus;
    private String note;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public PaymentEvent(UUID paymentId, PaymentStatus from, PaymentStatus to, String note) {
        this.paymentId = paymentId;
        this.fromStatus = from;
        this.toStatus = to;
        this.note = note;
    }

    public UUID getId() {
        return this.id;
    }

    public UUID getPaymentId() {
        return this.paymentId;
    }

    public PaymentStatus getFromStatus() {
        return this.fromStatus;
    }

    public PaymentStatus getToStatus() {
        return this.toStatus;
    }

    public String getNote() {
        return this.note;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setPaymentId(final UUID paymentId) {
        this.paymentId = paymentId;
    }

    public void setFromStatus(final PaymentStatus fromStatus) {
        this.fromStatus = fromStatus;
    }

    public void setToStatus(final PaymentStatus toStatus) {
        this.toStatus = toStatus;
    }

    public void setNote(final String note) {
        this.note = note;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    public PaymentEvent() {
    }
}
