package com.example.spamer.notification.application.port.in;

import java.time.Instant;
import java.util.UUID;

public interface ReceiveNotificationUseCase {

    /** Сохранить и доставить. @return {@code false}, если это повторная доставка */
    boolean receive(IncomingNotification notification);

    record IncomingNotification(UUID eventId, UUID userId, String type, String title,
                                String message, String source, Instant occurredAt) {
    }
}
