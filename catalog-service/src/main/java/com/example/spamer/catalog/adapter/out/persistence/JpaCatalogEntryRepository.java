package com.example.spamer.catalog.adapter.out.persistence;

import com.example.spamer.catalog.application.port.out.CatalogEntryRepository;
import com.example.spamer.catalog.domain.CatalogEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Реализация порта хранения на Spring Data JPA: переводит доменную модель в строку и обратно. */
@Component
@RequiredArgsConstructor
public class JpaCatalogEntryRepository implements CatalogEntryRepository {

    private final ServiceJpaRepository jpa;

    @Override
    public Optional<CatalogEntry> findById(UUID id) {
        return jpa.findById(id).map(JpaCatalogEntryRepository::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpa.existsById(id);
    }

    @Override
    public boolean existsByName(String name) {
        return jpa.existsByName(name);
    }

    @Override
    public CatalogEntry save(CatalogEntry entry) {
        ServiceJpaEntity row = jpa.findById(entry.id()).orElseGet(() -> {
            ServiceJpaEntity created = new ServiceJpaEntity();
            created.setId(entry.id());
            return created;
        });
        row.setName(entry.name());
        row.setDescription(entry.description());
        row.setPricePerMessage(entry.pricePerMessage());
        row.setActive(entry.active());
        return toDomain(jpa.save(row));
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    @Override
    public List<CatalogEntry> findPage(int page, int size) {
        return jpa.findAll(PageRequest.of(page, size, Sort.by("name"))).stream()
                .map(JpaCatalogEntryRepository::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return jpa.count();
    }

    static CatalogEntry toDomain(ServiceJpaEntity row) {
        return CatalogEntry.restore(row.getId(), row.getName(), row.getDescription(),
                row.getPricePerMessage(), row.isActive());
    }
}
