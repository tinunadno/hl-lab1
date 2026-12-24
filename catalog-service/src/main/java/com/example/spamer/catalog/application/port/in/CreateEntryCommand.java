package com.example.spamer.catalog.application.port.in;

import java.math.BigDecimal;

/** Данные нового сервиса (и полной замены через PUT). {@code active == null} — активен. */
public record CreateEntryCommand(
        String name,
        String description,
        BigDecimal pricePerMessage,
        Boolean active) {
}
