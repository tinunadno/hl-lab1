package com.example.spamer.catalog.adapter.out.outbox;

import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.common.kafka.EventPublisher.PublishFailedException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Переносит события из outbox в Kafka. Строка удаляется только после подтверждения брокера
 * ({@code acks=all}); при сбое отправка останавливается и повторяется на следующем шаге,
 * поэтому порядок событий одного сервиса сохраняется. Доставка «хотя бы один раз»:
 * консьюмеры применяют снимок идемпотентно, повтор им не вредит.
 */
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventJpaRepository outbox;
    private final EventPublisher publisher;

    @Scheduled(fixedDelayString = "${spamer.outbox.relay-delay-ms:1000}")
    public void relay() {
        relayBatch();
    }

    /** @return сколько событий отправлено */
    public int relayBatch() {
        List<OutboxEventJpaEntity> batch = outbox.findTop100ByOrderByIdAsc();
        int sent = 0;
        for (OutboxEventJpaEntity event : batch) {
            try {
                publisher.publishRaw(event.getTopic(), event.getEventKey(), event.getPayload());
            } catch (PublishFailedException e) {
                log.warn("Outbox relay paused, {} event(s) left: {}", batch.size() - sent, e.getMessage());
                break;
            }
            outbox.delete(event);
            sent++;
        }
        return sent;
    }
}
