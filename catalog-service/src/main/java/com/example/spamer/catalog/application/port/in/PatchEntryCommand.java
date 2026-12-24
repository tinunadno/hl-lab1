package com.example.spamer.catalog.application.port.in;

import java.math.BigDecimal;

/** Частичное изменение: {@code null} в поле означает «не менять». */
public record PatchEntryCommand(
        String name,
        String description,
        BigDecimal pricePerMessage,
        Boolean active) {
}
