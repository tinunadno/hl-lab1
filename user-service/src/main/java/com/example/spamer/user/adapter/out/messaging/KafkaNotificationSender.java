package com.example.spamer.user.adapter.out.messaging;

import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.Topics;
import com.example.spamer.user.application.port.out.NotificationSender;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Уведомления в Kafka: о пользователях — в {@code notifications.users}, о деньгах — в
 * {@code notifications.billing}. Ключ — id пользователя, поэтому уведомления одного
 * пользователя попадают в один раздел и читаются по порядку. Ошибки отправки логируются и
 * не прерывают основную операцию.
 */
@Component
@RequiredArgsConstructor
public class KafkaNotificationSender implements NotificationSender {

    static final String SOURCE = "user-service";
    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationSender.class);

    private final EventPublisher publisher;

    @Override
    public Mono<Void> send(Notification n) {
        NotificationEvent event = NotificationEvent.of(n.userId(), type(n.kind()), n.title(), n.message(), SOURCE);
        return Mono.fromFuture(() -> publisher.publishAsync(topic(n.kind()), n.userId().toString(), event))
                // send() может ждать метаданных брокера: не на потоке event loop
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(e -> {
                    log.warn("Notification {} for {} not sent: {}", n.kind(), n.userId(), e.getMessage());
                    return Mono.empty();
                });
    }

    static String topic(Kind kind) {
        return kind == Kind.BALANCE_REFUNDED ? Topics.NOTIFICATIONS_BILLING : Topics.NOTIFICATIONS_USERS;
    }

    static String type(Kind kind) {
        return switch (kind) {
            case USER_CREATED -> NotificationTypes.USER_CREATED;
            case SUBSCRIPTION_CREATED -> NotificationTypes.SUBSCRIPTION_CREATED;
            case BALANCE_REFUNDED -> NotificationTypes.BALANCE_REFUNDED;
        };
    }
}
