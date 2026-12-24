package com.example.spamer.dispatch.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

public interface SyncCatalogUseCase {

    void apply(CatalogSnapshot snapshot);

    record CatalogSnapshot(UUID id, String name, BigDecimal pricePerMessage, boolean active,
                           boolean deleted) {
    }
}
