package com.example.spamer.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Снимок сервиса каталога после изменения (event-carried state transfer). Консьюмер не ходит
 * в catalog-service за подробностями: всё нужное уже в событии.
 *
 * @param deleted {@code true}, если сервис удалён; остальные поля тогда могут быть пустыми
 */
public record CatalogServiceEvent(
        UUID id,
        String name,
        BigDecimal pricePerMessage,
        boolean active,
        boolean deleted,
        Instant occurredAt) {

    public static CatalogServiceEvent changed(
            UUID id, String name, BigDecimal pricePerMessage, boolean active) {
        return new CatalogServiceEvent(id, name, pricePerMessage, active, false, Instant.now());
    }

    public static CatalogServiceEvent removed(UUID id) {
        return new CatalogServiceEvent(id, null, null, false, true, Instant.now());
    }
}
