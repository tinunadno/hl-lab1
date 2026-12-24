package com.example.spamer.user.domain;

import java.util.UUID;

/**
 * Локальная копия сервиса из каталога: ровно то, что нужно для подписки. Обновляется по
 * событиям из Kafka, поэтому подписка не ходит в catalog-service по сети.
 */
public record CatalogServiceRef(UUID id, String name, boolean active) {
}
