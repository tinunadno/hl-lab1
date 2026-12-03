package com.example.spamer.user.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Пользователь в ответах user-service. Тот же класс получает dispatch-service через Feign. */
public record UserResponse(
        UUID id,
        String username,
        String email,
        UserRole role,
        BigDecimal balance,
        Instant createdAt,
        Instant updatedAt) {
}
