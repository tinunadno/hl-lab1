package com.example.spamer.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Команда «верни деньги за операцию». Возврат идемпотентен по {@code operationId}: повторная
 * доставка того же сообщения деньги второй раз не начислит.
 */
public record RefundCommand(
        UUID operationId,
        UUID userId,
        UUID spamLogId,
        String reason,
        Instant requestedAt) {
}
