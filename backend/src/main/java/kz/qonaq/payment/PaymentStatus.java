package kz.qonaq.payment;

import java.util.Map;
import java.util.Set;

/**
 * Статусы платежа и разрешённые переходы.
 * PENDING → HELD → RELEASED → PAID_OUT
 * PENDING → FAILED | EXPIRED
 * HELD → REFUNDED
 */
public enum PaymentStatus {
    PENDING, HELD, RELEASED, PAID_OUT, REFUNDED, FAILED, EXPIRED;

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED = Map.of(
            PENDING, Set.of(HELD, FAILED, EXPIRED),
            HELD, Set.of(RELEASED, REFUNDED),
            RELEASED, Set.of(PAID_OUT)
    );

    public boolean canMoveTo(PaymentStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }
}
