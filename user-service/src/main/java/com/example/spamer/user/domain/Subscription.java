package com.example.spamer.user.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Подписка пользователя на сервис каталога со скидкой в процентах. */
public record Subscription(UUID userId, UUID serviceId, Instant subscribedAt, BigDecimal discountPercent) {
}
