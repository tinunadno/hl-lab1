package com.example.spamer.dispatch.adapter.out.persistence;

import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.domain.CatalogOffer;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaCatalogReplica implements CatalogReplica {

    private final CatalogOfferJpaRepository jpa;

    @Override
    public Optional<CatalogOffer> find(UUID id) {
        return jpa.findById(id).map(e -> new CatalogOffer(e.getId(), e.getName(),
                e.getPricePerMessage(), e.isActive()));
    }

    @Override
    public void upsert(CatalogOffer offer) {
        CatalogOfferJpaEntity row = jpa.findById(offer.id()).orElseGet(CatalogOfferJpaEntity::new);
        row.setId(offer.id());
        row.setName(offer.name());
        row.setPricePerMessage(offer.pricePerMessage());
        row.setActive(offer.active());
        row.setUpdatedAt(Instant.now());
        jpa.save(row);
    }

    @Override
    public void remove(UUID id) {
        if (jpa.existsById(id)) {
            jpa.deleteById(id);
        }
    }
}
