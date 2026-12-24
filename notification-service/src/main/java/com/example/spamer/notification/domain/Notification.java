package com.example.spamer.notification.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Уведомление для пользователя. {@code id} совпадает с {@code eventId} сообщения из Kafka:
 * повторная доставка того же сообщения не создаёт второго уведомления.
 */
public final class Notification {

    private final UUID id;
    private final UUID userId;
    private final String type;
    private final String title;
    private final String message;
    private final String source;
    private final Instant createdAt;
    private Instant readAt;

    private Notification(UUID id, UUID userId, String type, String title, String message,
                         String source, Instant createdAt, Instant readAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.type = type;
        this.title = title;
        this.message = message;
        this.source = source;
        this.createdAt = createdAt;
        this.readAt = readAt;
    }

    public static Notification received(UUID eventId, UUID userId, String type, String title,
                                        String message, String source, Instant createdAt) {
        return new Notification(eventId, userId, type, title, message, source, createdAt, null);
    }

    public static Notification restore(UUID id, UUID userId, String type, String title, String message,
                                       String source, Instant createdAt, Instant readAt) {
        return new Notification(id, userId, type, title, message, source, createdAt, readAt);
    }

    /** Повторная отметка ничего не меняет: время первого прочтения сохраняется. */
    public void markRead(Instant at) {
        if (readAt == null) {
            readAt = at;
        }
    }

    public boolean isRead() {
        return readAt != null;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String message() {
        return message;
    }

    public String source() {
        return source;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant readAt() {
        return readAt;
    }
}
