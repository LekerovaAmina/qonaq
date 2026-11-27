package kz.qonaq.payment;

import jakarta.persistence.*;
import kz.qonaq.common.ApiException;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false, unique = true)
    private UUID bookingId;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;
    /**
     * Деньги — только целые тиыны (1 ₸ = 100 тиын), никаких float/double
     */
    @Column(name = "amount_tiyn", nullable = false)
    private long amountTiyn;
    @Column(name = "refund_amount_tiyn")
    private Long refundAmountTiyn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;
    /**
     * Ключ идемпотентности от клиента: повторный запрос не создаст вторую бронь/платёж
     */
    @Column(name = "idempotency_key", unique = true)
    private String idempotencyKey;
    /**
     * ID платежа у провайдера; UNIQUE защищает от двойной обработки webhook
     */
    @Column(name = "provider_payment_id", unique = true)
    private String providerPaymentId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /**
     * Единая точка смены статуса: запрещённый переход = ошибка.
     */
    public PaymentStatus moveTo(PaymentStatus next) {
        if (!status.canMoveTo(next)) {
            throw ApiException.conflict("BAD_PAYMENT_TRANSITION", "Нельзя перевести платёж из " + status + " в " + next);
        }
        PaymentStatus prev = status;
        status = next;
        updatedAt = Instant.now();
        return prev;
    }

    public UUID getId() {
        return this.id;
    }

    public UUID getBookingId() {
        return this.bookingId;
    }

    public PaymentMethod getMethod() {
        return this.method;
    }

    /**
     * Деньги — только целые тиыны (1 ₸ = 100 тиын), никаких float/double
     */
    public long getAmountTiyn() {
        return this.amountTiyn;
    }

    public Long getRefundAmountTiyn() {
        return this.refundAmountTiyn;
    }

    public PaymentStatus getStatus() {
        return this.status;
    }

    /**
     * Ключ идемпотентности от клиента: повторный запрос не создаст вторую бронь/платёж
     */
    public String getIdempotencyKey() {
        return this.idempotencyKey;
    }

    /**
     * ID платежа у провайдера; UNIQUE защищает от двойной обработки webhook
     */
    public String getProviderPaymentId() {
        return this.providerPaymentId;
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

    public void setBookingId(final UUID bookingId) {
        this.bookingId = bookingId;
    }

    public void setMethod(final PaymentMethod method) {
        this.method = method;
    }

    /**
     * Деньги — только целые тиыны (1 ₸ = 100 тиын), никаких float/double
     */
    public void setAmountTiyn(final long amountTiyn) {
        this.amountTiyn = amountTiyn;
    }

    public void setRefundAmountTiyn(final Long refundAmountTiyn) {
        this.refundAmountTiyn = refundAmountTiyn;
    }

    public void setStatus(final PaymentStatus status) {
        this.status = status;
    }

    /**
     * Ключ идемпотентности от клиента: повторный запрос не создаст вторую бронь/платёж
     */
    public void setIdempotencyKey(final String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    /**
     * ID платежа у провайдера; UNIQUE защищает от двойной обработки webhook
     */
    public void setProviderPaymentId(final String providerPaymentId) {
        this.providerPaymentId = providerPaymentId;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(final Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
