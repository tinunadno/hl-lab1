package com.example.spamer.dispatch.application.service;

import com.example.spamer.dispatch.application.port.in.SyncCatalogUseCase;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.CatalogOffer;

public class CatalogSyncService implements SyncCatalogUseCase {

    private final CatalogReplica replica;
    private final TransactionRunner tx;

    public CatalogSyncService(CatalogReplica replica, TransactionRunner tx) {
        this.replica = replica;
        this.tx = tx;
    }

    @Override
    public void apply(CatalogSnapshot s) {
        tx.run(() -> {
            if (s.deleted()) {
                replica.remove(s.id());
            } else {
                replica.upsert(new CatalogOffer(s.id(), s.name(), s.pricePerMessage(), s.active()));
            }
        });
    }
}
