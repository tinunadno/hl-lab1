package com.example.spamer.catalog.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Строка таблицы {@code services}. Существует только в адаптере хранения. */
@Getter
@Setter
@Entity
@Table(name = "services")
public class ServiceJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 128)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal pricePerMessage;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
