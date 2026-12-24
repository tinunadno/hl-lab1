package com.example.spamer.catalog.adapter.out.outbox;

import com.example.spamer.catalog.application.port.out.CatalogEventPublisher;
import com.example.spamer.catalog.domain.CatalogEntry;
import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.Topics;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Transactional outbox: событие пишется в таблицу {@code outbox_events} в той же транзакции,
 * что и сам каталог. Если транзакция откатится, события не будет; если Kafka недоступна,
 * событие дождётся её в таблице. В Kafka его отправляет {@link OutboxRelay}.
 */
@Component
@RequiredArgsConstructor
public class OutboxCatalogEventPublisher implements CatalogEventPublisher {

    private final OutboxEventJpaRepository outbox;
    private final EventCodec codec;

    @Override
    public void entryChanged(CatalogEntry entry) {
        append(entry.id(), CatalogServiceEvent.changed(
                entry.id(), entry.name(), entry.pricePerMessage(), entry.active()));
    }

    @Override
    public void entryDeleted(UUID id) {
        append(id, CatalogServiceEvent.removed(id));
    }

    private void append(UUID id, CatalogServiceEvent event) {
        OutboxEventJpaEntity row = new OutboxEventJpaEntity();
        row.setTopic(Topics.CATALOG_SERVICES);
        row.setEventKey(id.toString());
        row.setPayload(codec.write(event));
        row.setCreatedAt(Instant.now());
        outbox.save(row);
    }
}
