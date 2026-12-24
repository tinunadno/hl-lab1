package com.example.spamer.notification.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID userId,
        String type,
        String title,
        String message,
        String source,
        Instant createdAt,
        Instant readAt,
        boolean read) {
}
