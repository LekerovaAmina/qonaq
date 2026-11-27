package kz.qonaq.payment;

/**
 * Платёжный провайдер. На хакатоне — MockPaymentProvider.
 * Настоящий провайдер подключается новым классом с этим интерфейсом, остальной код не меняется.
 */
public interface PaymentProvider {

    /** Создать платёж у провайдера, вернуть его ID. Результат придёт позже через webhook. */
    String createPayment(Payment payment);

    /** Вернуть деньги туристу (полностью или частично). */
    void refund(Payment payment, long amountTiyn);

    /** Перевести деньги хозяину. */
    void payout(Payout payout);
}
