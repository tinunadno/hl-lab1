package com.example.spamer.user.application.service;

import com.example.spamer.user.application.port.in.SyncCatalogUseCase;
import com.example.spamer.user.application.port.out.CatalogReplica;
import com.example.spamer.user.domain.CatalogServiceRef;
import reactor.core.publisher.Mono;

public class CatalogSyncService implements SyncCatalogUseCase {

    private final CatalogReplica replica;

    public CatalogSyncService(CatalogReplica replica) {
        this.replica = replica;
    }

    @Override
    public Mono<Void> apply(CatalogSnapshot snapshot) {
        return snapshot.deleted()
                ? replica.remove(snapshot.id())
                : replica.upsert(new CatalogServiceRef(snapshot.id(), snapshot.name(), snapshot.active()));
    }
}
