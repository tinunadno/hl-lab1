package com.example.spamer.dispatch.application.port.out;

import com.example.spamer.dispatch.domain.CatalogOffer;
import java.util.Optional;
import java.util.UUID;

public interface CatalogReplica {

    Optional<CatalogOffer> find(UUID id);

    void upsert(CatalogOffer offer);

    void remove(UUID id);
}
