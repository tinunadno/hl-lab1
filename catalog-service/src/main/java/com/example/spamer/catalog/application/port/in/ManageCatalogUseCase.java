package com.example.spamer.catalog.application.port.in;

import com.example.spamer.catalog.domain.CatalogEntry;
import java.util.List;
import java.util.UUID;

/** Сценарии работы с каталогом сервисов. Каждое изменение публикуется как событие. */
public interface ManageCatalogUseCase {

    CatalogEntry create(CreateEntryCommand command);

    CatalogEntry get(UUID id);

    List<CatalogEntry> list(int page, int size);

    long count();

    CatalogEntry replace(UUID id, CreateEntryCommand command);

    CatalogEntry patch(UUID id, PatchEntryCommand command);

    void delete(UUID id);
}
