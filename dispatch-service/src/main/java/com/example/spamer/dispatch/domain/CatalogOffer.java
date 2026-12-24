package com.example.spamer.dispatch.domain;

import com.example.spamer.common.error.BusinessException;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Сервис каталога в том виде, в каком он нужен для рассылки: цена и активность. Локальная копия,
 * которую обновляют события из Kafka.
 */
public record CatalogOffer(UUID id, String name, BigDecimal pricePerMessage, boolean active) {

    public BigDecimal costOf(int messages) {
        return pricePerMessage.multiply(BigDecimal.valueOf(messages));
    }

    public void ensureActive() {
        if (!active) {
            throw new BusinessException("Service is not active: " + name);
        }
    }
}
