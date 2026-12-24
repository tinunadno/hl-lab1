package com.example.spamer.catalog.application.service;

import com.example.spamer.catalog.application.port.in.CreateEntryCommand;
import com.example.spamer.catalog.application.port.in.ManageCatalogUseCase;
import com.example.spamer.catalog.application.port.in.PatchEntryCommand;
import com.example.spamer.catalog.application.port.out.CatalogEntryRepository;
import com.example.spamer.catalog.application.port.out.CatalogEventPublisher;
import com.example.spamer.catalog.application.port.out.TransactionRunner;
import com.example.spamer.catalog.domain.CatalogEntry;
import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.NotFoundException;
import java.util.List;
import java.util.UUID;

/**
 * Реализация сценариев каталога. Обычный Java-класс без аннотаций Spring: зависимости
 * приходят через порты, бин собирается в {@code config.UseCaseConfig}.
 */
public class CatalogManagementService implements ManageCatalogUseCase {

    private final CatalogEntryRepository repo;
    private final CatalogEventPublisher events;
    private final TransactionRunner tx;

    public CatalogManagementService(
            CatalogEntryRepository repo, CatalogEventPublisher events, TransactionRunner tx) {
        this.repo = repo;
        this.events = events;
        this.tx = tx;
    }

    @Override
    public CatalogEntry create(CreateEntryCommand cmd) {
        return tx.inTransaction(() -> {
            ensureNameFree(cmd.name());
            CatalogEntry entry = CatalogEntry.create(
                    cmd.name(), cmd.description(), cmd.pricePerMessage(), cmd.active());
            return saveAndPublish(entry);
        });
    }

    @Override
    public CatalogEntry get(UUID id) {
        return tx.readOnly(() -> find(id));
    }

    @Override
    public List<CatalogEntry> list(int page, int size) {
        return tx.readOnly(() -> repo.findPage(page, size));
    }

    @Override
    public long count() {
        return tx.readOnly(repo::count);
    }

    @Override
    public CatalogEntry replace(UUID id, CreateEntryCommand cmd) {
        return tx.inTransaction(() -> {
            CatalogEntry entry = find(id);
            if (!entry.name().equals(cmd.name())) {
                ensureNameFree(cmd.name());
            }
            entry.replaceWith(cmd.name(), cmd.description(), cmd.pricePerMessage(), cmd.active());
            return saveAndPublish(entry);
        });
    }

    @Override
    public CatalogEntry patch(UUID id, PatchEntryCommand cmd) {
        return tx.inTransaction(() -> {
            CatalogEntry entry = find(id);
            if (cmd.name() != null && !cmd.name().equals(entry.name())) {
                ensureNameFree(cmd.name());
                entry.rename(cmd.name());
            }
            if (cmd.description() != null) {
                entry.describe(cmd.description());
            }
            if (cmd.pricePerMessage() != null) {
                entry.reprice(cmd.pricePerMessage());
            }
            if (cmd.active() != null) {
                entry.setActive(cmd.active());
            }
            return saveAndPublish(entry);
        });
    }

    @Override
    public void delete(UUID id) {
        tx.inTransaction(() -> {
            if (!repo.existsById(id)) {
                throw NotFoundException.of("Service", id);
            }
            repo.deleteById(id);
            events.entryDeleted(id);
            return null;
        });
    }

    private CatalogEntry saveAndPublish(CatalogEntry entry) {
        CatalogEntry saved = repo.save(entry);
        events.entryChanged(saved);
        return saved;
    }

    private CatalogEntry find(UUID id) {
        return repo.findById(id).orElseThrow(() -> NotFoundException.of("Service", id));
    }

    private void ensureNameFree(String name) {
        if (repo.existsByName(name)) {
            throw new ConflictException("Service name already exists: " + name);
        }
    }
}
