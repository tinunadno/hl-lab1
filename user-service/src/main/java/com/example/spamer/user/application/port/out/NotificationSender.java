package com.example.spamer.user.application.port.out;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Уведомить пользователя. Доставка «по возможности»: сбой отправки не должен отменять
 * операцию, о которой уведомляем, поэтому реализация сама гасит ошибки.
 */
public interface NotificationSender {

    Mono<Void> send(Notification notification);

    enum Kind {
        USER_CREATED,
        SUBSCRIPTION_CREATED,
        BALANCE_REFUNDED
    }

    record Notification(UUID userId, Kind kind, String title, String message) {
    }
}
