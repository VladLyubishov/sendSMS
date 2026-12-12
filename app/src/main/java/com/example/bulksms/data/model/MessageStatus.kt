package com.example.bulksms.data.model

/**
 * Жизненный цикл SMS-сообщения.
 */
enum class MessageStatus {
    /** Сообщение создано и ожидает отправки. */
    PENDING,

    /** SmsManager подтвердил передачу сообщения оператору. */
    SENT,

    /** Оператор прислал отчёт о доставке. */
    DELIVERED,

    /** Отправка завершилась ошибкой. */
    FAILED
}
