package com.example.spamer.user.adapter.in.messaging;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.Topics;
import com.example.spamer.user.application.port.in.SyncCatalogUseCase;
import com.example.spamer.user.application.port.in.SyncCatalogUseCase.CatalogSnapshot;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Поддерживает локальную копию каталога по compacted-топику {@code catalog.services}. */
@Component
@RequiredArgsConstructor
public class CatalogEventsListener {

    private final SyncCatalogUseCase catalog;
    private final EventCodec codec;

    @KafkaListener(topics = Topics.CATALOG_SERVICES)
    public void onCatalogEvent(String payload) {
        CatalogServiceEvent e = codec.read(payload, CatalogServiceEvent.class);
        catalog.apply(new CatalogSnapshot(e.id(), e.name(), e.active(), e.deleted()))
                .block(Duration.ofSeconds(30));
    }
}
