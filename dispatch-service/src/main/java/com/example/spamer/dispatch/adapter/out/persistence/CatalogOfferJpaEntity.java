package com.example.spamer.dispatch.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Локальная копия сервиса каталога (из топика {@code catalog.services}). */
@Getter
@Setter
@Entity
@Table(name = "catalog_services")
public class CatalogOfferJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal pricePerMessage;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant updatedAt;
}
