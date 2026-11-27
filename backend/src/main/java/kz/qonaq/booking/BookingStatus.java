package kz.qonaq.booking;

public enum BookingStatus {
    /** Места зарезервированы, ждём оплату (15 минут) */
    PENDING,
    /** Оплачено, деньги удержаны платформой */
    CONFIRMED,
    /** Встреча состоялась */
    COMPLETED,
    /** Отменено туристом или истекло время оплаты */
    CANCELLED
}
