package com.example.spamer.user.application.port.in;

import java.util.UUID;
import reactor.core.publisher.Mono;

/** Применить изменение каталога к локальной копии. Повтор того же снимка ничего не портит. */
public interface SyncCatalogUseCase {

    Mono<Void> apply(CatalogSnapshot snapshot);

    record CatalogSnapshot(UUID id, String name, boolean active, boolean deleted) {
    }
}
