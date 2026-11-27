package kz.qonaq.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.UUID;

/**
 * Демо-провайдер: денег не списывает. Через пару секунд сам "присылает" успешный webhook,
 * как это сделал бы настоящий провайдер.
 */
@Component
public class MockPaymentProvider implements PaymentProvider {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MockPaymentProvider.class);
    private final TaskScheduler scheduler;
    private final PaymentService paymentService;
    private final long delayMs;

    public MockPaymentProvider(TaskScheduler scheduler, @Lazy PaymentService paymentService, @Value("${qonaq.payment.mock-confirm-delay-ms}") long delayMs) {
        this.scheduler = scheduler;
        this.paymentService = paymentService;
        this.delayMs = delayMs;
    }

    @Override
    public String createPayment(Payment payment) {
        String providerId = "mock_" + UUID.randomUUID();
        scheduler.schedule(() -> {
            try {
                paymentService.handleProviderResult(providerId, true, "mock: оплата подтверждена");
            } catch (Exception e) {
                log.warn("Mock webhook не обработан: {}", e.getMessage());
            }
        }, Instant.now().plusMillis(delayMs));
        log.info("Mock: создан платёж {} на {} тиын ({})", providerId, payment.getAmountTiyn(), payment.getMethod());
        return providerId;
    }

    @Override
    public void refund(Payment payment, long amountTiyn) {
        log.info("Mock: возврат {} тиын по платежу {}", amountTiyn, payment.getProviderPaymentId());
    }

    @Override
    public void payout(Payout payout) {
        log.info("Mock: выплата {} тиын хозяину {}", payout.getHostAmountTiyn(), payout.getHostId());
    }
}
