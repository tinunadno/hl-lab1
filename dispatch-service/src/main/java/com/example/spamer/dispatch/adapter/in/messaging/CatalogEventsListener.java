package com.example.spamer.dispatch.adapter.in.messaging;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.dispatch.application.port.in.SyncCatalogUseCase;
import com.example.spamer.dispatch.application.port.in.SyncCatalogUseCase.CatalogSnapshot;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.Topics;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Поддерживает локальную копию каталога (цены) по compacted-топику {@code catalog.services}.
 * Благодаря ей рассылка не делает сетевого вызова в catalog-service.
 */
@Component
@RequiredArgsConstructor
public class CatalogEventsListener {

    private final SyncCatalogUseCase catalog;
    private final EventCodec codec;

    @KafkaListener(topics = Topics.CATALOG_SERVICES)
    public void onCatalogEvent(String payload) {
        CatalogServiceEvent e = codec.read(payload, CatalogServiceEvent.class);
        catalog.apply(new CatalogSnapshot(e.id(), e.name(), e.pricePerMessage(), e.active(), e.deleted()));
    }
}
