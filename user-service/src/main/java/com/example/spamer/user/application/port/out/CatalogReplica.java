package com.example.spamer.user.application.port.out;

import com.example.spamer.user.domain.CatalogServiceRef;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** Локальная копия каталога сервисов. */
public interface CatalogReplica {

    Mono<CatalogServiceRef> find(UUID id);

    Mono<Void> upsert(CatalogServiceRef service);

    Mono<Void> remove(UUID id);
}
