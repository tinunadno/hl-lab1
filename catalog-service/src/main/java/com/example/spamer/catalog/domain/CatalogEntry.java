package com.example.spamer.catalog.domain;

import com.example.spamer.common.error.BusinessException;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Сервис рассылки в каталоге: имя, описание, цена одного сообщения и признак активности.
 * Чистая доменная модель: не знает ни о базе данных, ни о вебе, ни о Kafka.
 */
public final class CatalogEntry {

    public static final int MAX_NAME_LENGTH = 128;

    private final UUID id;
    private String name;
    private String description;
    private BigDecimal pricePerMessage;
    private boolean active;

    private CatalogEntry(UUID id, String name, String description,
                         BigDecimal pricePerMessage, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        rename(name);
        describe(description);
        reprice(pricePerMessage);
        this.active = active;
    }

    /** Новый сервис; без явного признака активности он активен. */
    public static CatalogEntry create(String name, String description,
                                      BigDecimal pricePerMessage, Boolean active) {
        return new CatalogEntry(UUID.randomUUID(), name, description, pricePerMessage,
                active == null || active);
    }

    /** Восстановить из хранилища. */
    public static CatalogEntry restore(UUID id, String name, String description,
                                       BigDecimal pricePerMessage, boolean active) {
        return new CatalogEntry(id, name, description, pricePerMessage, active);
    }

    /** Полная замена (PUT): незаданная активность снова означает «активен». */
    public void replaceWith(String name, String description, BigDecimal pricePerMessage, Boolean active) {
        rename(name);
        describe(description);
        reprice(pricePerMessage);
        this.active = active == null || active;
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new BusinessException("Service name must not be blank");
        }
        if (newName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("Service name is longer than " + MAX_NAME_LENGTH);
        }
        this.name = newName;
    }

    public void describe(String newDescription) {
        this.description = newDescription;
    }

    public void reprice(BigDecimal newPrice) {
        if (newPrice == null || newPrice.signum() <= 0) {
            throw new BusinessException("Price per message must be positive");
        }
        this.pricePerMessage = newPrice;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public BigDecimal pricePerMessage() {
        return pricePerMessage;
    }

    public boolean active() {
        return active;
    }
}
