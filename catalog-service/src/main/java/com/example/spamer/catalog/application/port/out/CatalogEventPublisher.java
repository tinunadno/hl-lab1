package com.example.spamer.catalog.application.port.out;

import com.example.spamer.catalog.domain.CatalogEntry;
import java.util.UUID;

/**
 * Сообщает остальной системе об изменении каталога. Вызывается внутри той же транзакции, что
 * и запись в базу: реализация через outbox гарантирует, что событие уйдёт тогда и только тогда,
 * когда изменение сохранено.
 */
public interface CatalogEventPublisher {

    void entryChanged(CatalogEntry entry);

    void entryDeleted(UUID id);
}
