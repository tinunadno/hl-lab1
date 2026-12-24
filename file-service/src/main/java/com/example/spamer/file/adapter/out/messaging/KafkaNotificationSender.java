package com.example.spamer.file.adapter.out.messaging;

import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.Topics;
import com.example.spamer.file.application.port.out.NotificationSender;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Уведомления о файлах в {@code notifications.files}, без ожидания подтверждения. */
@Component
@RequiredArgsConstructor
public class KafkaNotificationSender implements NotificationSender {

    static final String SOURCE = "file-service";
    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationSender.class);

    private final EventPublisher publisher;

    @Override
    public void send(Notification n) {
        String type = n.kind() == Kind.FILE_UPLOADED ? NotificationTypes.FILE_UPLOADED : NotificationTypes.FILE_DELETED;
        NotificationEvent event = NotificationEvent.of(n.userId(), type, n.title(), n.message(), SOURCE);
        try {
            publisher.publishAsync(Topics.NOTIFICATIONS_FILES, n.userId().toString(), event)
                    .exceptionally(e -> {
                        log.warn("Notification {} for {} not sent: {}", type, n.userId(), e.getMessage());
                        return null;
                    });
        } catch (RuntimeException e) {
            log.warn("Notification {} for {} not sent: {}", type, n.userId(), e.getMessage());
        }
    }
}
