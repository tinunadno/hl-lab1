package com.example.spamer.notification.adapter.in.messaging;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.Topics;
import com.example.spamer.notification.application.port.in.ReceiveNotificationUseCase;
import com.example.spamer.notification.application.port.in.ReceiveNotificationUseCase.IncomingNotification;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Одна подписка на все топики уведомлений ({@code notifications.users}, {@code .billing},
 * {@code .dispatch}, {@code .files}) по шаблону имени. Новый топик с таким префиксом
 * подхватится без изменения кода.
 */
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final ReceiveNotificationUseCase notifications;
    private final EventCodec codec;

    @KafkaListener(topicPattern = Topics.NOTIFICATIONS_PATTERN)
    public void onNotification(String payload, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        NotificationEvent e = codec.read(payload, NotificationEvent.class);
        String source = e.source() != null ? e.source() : topic;
        notifications.receive(new IncomingNotification(e.eventId(), e.userId(), e.type(), e.title(),
                e.message(), source, e.occurredAt()));
    }
}
