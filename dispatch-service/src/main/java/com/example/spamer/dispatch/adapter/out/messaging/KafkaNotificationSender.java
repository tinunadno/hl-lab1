package com.example.spamer.dispatch.adapter.out.messaging;

import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.dispatch.application.port.out.NotificationSender;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.Topics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Уведомления о рассылках в {@code notifications.dispatch}, без ожидания подтверждения. */
@Component
@RequiredArgsConstructor
public class KafkaNotificationSender implements NotificationSender {

    static final String SOURCE = "dispatch-service";
    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationSender.class);

    private final EventPublisher publisher;

    @Override
    public void send(Notification n) {
        String type = n.kind() == Kind.SPAM_SENT ? NotificationTypes.SPAM_SENT : NotificationTypes.SPAM_FAILED;
        NotificationEvent event = NotificationEvent.of(n.userId(), type, n.title(), n.message(), SOURCE);
        try {
            publisher.publishAsync(Topics.NOTIFICATIONS_DISPATCH, n.userId().toString(), event)
                    .exceptionally(e -> {
                        log.warn("Notification {} for {} not sent: {}", type, n.userId(), e.getMessage());
                        return null;
                    });
        } catch (RuntimeException e) {
            log.warn("Notification {} for {} not sent: {}", type, n.userId(), e.getMessage());
        }
    }
}
