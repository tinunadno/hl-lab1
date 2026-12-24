package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.application.port.out.CatalogReplica;
import com.example.spamer.user.domain.CatalogServiceRef;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Таблица {@code catalog_services} — копия каталога, которую наполняют события из Kafka. */
@Component
@RequiredArgsConstructor
public class R2dbcCatalogReplica implements CatalogReplica {

    private final DatabaseClient db;

    @Override
    public Mono<CatalogServiceRef> find(UUID id) {
        return db.sql("SELECT id, name, active FROM catalog_services WHERE id = :id")
                .bind("id", id)
                .map((row, metadata) -> new CatalogServiceRef(
                        row.get("id", UUID.class),
                        row.get("name", String.class),
                        Boolean.TRUE.equals(row.get("active", Boolean.class))))
                .one();
    }

    @Override
    public Mono<Void> upsert(CatalogServiceRef service) {
        return db.sql("""
                        INSERT INTO catalog_services (id, name, active, updated_at)
                        VALUES (:id, :name, :active, now())
                        ON CONFLICT (id) DO UPDATE
                        SET name = EXCLUDED.name, active = EXCLUDED.active, updated_at = now()
                        """)
                .bind("id", service.id())
                .bind("name", service.name())
                .bind("active", service.active())
                .fetch().rowsUpdated()
                .then();
    }

    @Override
    public Mono<Void> remove(UUID id) {
        return db.sql("DELETE FROM catalog_services WHERE id = :id")
                .bind("id", id)
                .fetch().rowsUpdated()
                .then();
    }
}
