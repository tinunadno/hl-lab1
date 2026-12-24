package com.example.spamer.catalog.application.port.out;

import com.example.spamer.catalog.domain.CatalogEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Хранилище каталога. Реализация — JPA-адаптер. */
public interface CatalogEntryRepository {

    Optional<CatalogEntry> findById(UUID id);

    boolean existsById(UUID id);

    boolean existsByName(String name);

    CatalogEntry save(CatalogEntry entry);

    void deleteById(UUID id);

    List<CatalogEntry> findPage(int page, int size);

    long count();
}
