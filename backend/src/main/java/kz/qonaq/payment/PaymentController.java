package kz.qonaq.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentService paymentService;
    private final PaymentRepository payments;
    private final PayoutRepository payouts;
    @Value("${qonaq.payment.webhook-secret}")
    private String webhookSecret;


    public record PayRequest(@NotNull PaymentMethod method) {
    }


    public record WebhookRequest(@NotBlank String providerPaymentId, boolean success, String note) {
    }


    public record PayoutDto(UUID id, UUID bookingId, long hostAmountTiyn, long commissionTiyn, Payout.Status status) {
        static PayoutDto from(Payout p) {
            return new PayoutDto(p.getId(), p.getBookingId(), p.getHostAmountTiyn(), p.getCommissionTiyn(), p.getStatus());
        }
    }


    public record EarningsDto(long paidTiyn, long pendingTiyn, List<PayoutDto> payouts) {
    }

    /**
     * Начать оплату. Результат приходит асинхронно — приложение опрашивает GET /payments/{bookingId}.
     */
    @PostMapping("/payments/{bookingId}/pay")
    public PaymentService.PaymentDto pay(@PathVariable UUID bookingId, @Valid @RequestBody PayRequest req) {
        return paymentService.startPayment(UserPrincipal.current().id(), bookingId, req.method());
    }

    @GetMapping("/payments/{bookingId}")
    public PaymentService.PaymentDto status(@PathVariable UUID bookingId) {
        return payments.findByBookingId(bookingId).map(PaymentService.PaymentDto::from).orElseThrow(() -> ApiException.notFound("Платёж"));
    }

    /**
     * Webhook провайдера. Проверяем секрет в заголовке (у настоящего провайдера — подпись).
     */
    @PostMapping("/payments/webhook")
    public void webhook(@RequestHeader(value = "X-Webhook-Secret", required = false) String secret, @Valid @RequestBody WebhookRequest req) {
        if (secret == null || !MessageDigest.isEqual(secret.getBytes(StandardCharsets.UTF_8), webhookSecret.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_SIGNATURE", "Неверная подпись webhook");
        }
        paymentService.handleProviderResult(req.providerPaymentId(), req.success(), req.note());
    }

    /**
     * Кабинет хозяина/гида: заработано и ожидает выплаты
     */
    @GetMapping("/payouts/my")
    public EarningsDto myPayouts() {
        List<Payout> list = payouts.findByHostIdOrderByCreatedAtDesc(UserPrincipal.current().id());
        long paid = list.stream().filter(p -> p.getStatus() == Payout.Status.PAID).mapToLong(Payout::getHostAmountTiyn).sum();
        long pending = list.stream().filter(p -> p.getStatus() == Payout.Status.PENDING).mapToLong(Payout::getHostAmountTiyn).sum();
        return new EarningsDto(paid, pending, list.stream().map(PayoutDto::from).toList());
    }

    @GetMapping("/admin/payouts")
    public List<PayoutDto> pendingPayouts() {
        return payouts.findByStatus(Payout.Status.PENDING).stream().map(PayoutDto::from).toList();
    }

    @PostMapping("/admin/payouts/{id}/paid")
    public PayoutDto markPaid(@PathVariable UUID id) {
        return PayoutDto.from(paymentService.markPaidOut(id));
    }

    public PaymentController(final PaymentService paymentService, final PaymentRepository payments, final PayoutRepository payouts) {
        this.paymentService = paymentService;
        this.payments = payments;
        this.payouts = payouts;
    }
}
