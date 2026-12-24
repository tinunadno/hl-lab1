package com.example.spamer.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Уведомление для пользователя. {@code eventId} уникален: notification-service по нему
 * отбрасывает повторную доставку того же сообщения.
 *
 * @param type   один из {@link NotificationTypes}
 * @param source сервис-отправитель
 */
public record NotificationEvent(
        UUID eventId,
        UUID userId,
        String type,
        String title,
        String message,
        String source,
        Instant occurredAt) {

    public static NotificationEvent of(
            UUID userId, String type, String title, String message, String source) {
        return new NotificationEvent(
                UUID.randomUUID(), userId, type, title, message, source, Instant.now());
    }
}
