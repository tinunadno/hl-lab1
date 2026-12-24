package com.example.spamer.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.catalog.application.port.in.CreateEntryCommand;
import com.example.spamer.catalog.application.port.in.PatchEntryCommand;
import com.example.spamer.catalog.application.port.out.CatalogEntryRepository;
import com.example.spamer.catalog.application.port.out.CatalogEventPublisher;
import com.example.spamer.catalog.application.port.out.TransactionRunner;
import com.example.spamer.catalog.application.service.CatalogManagementService;
import com.example.spamer.catalog.domain.CatalogEntry;
import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.NotFoundException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Сценарии каталога без Spring и базы: порты заменены простыми реализациями в памяти. */
class CatalogManagementServiceTest {

    final InMemoryRepository repo = new InMemoryRepository();
    final List<String> published = new ArrayList<>();
    final CatalogEventPublisher events = new CatalogEventPublisher() {
        @Override
        public void entryChanged(CatalogEntry entry) {
            published.add("changed:" + entry.name() + ":" + entry.pricePerMessage());
        }

        @Override
        public void entryDeleted(UUID id) {
            published.add("deleted:" + id);
        }
    };
    final TransactionRunner tx = new TransactionRunner() {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T readOnly(Supplier<T> work) {
            return work.get();
        }
    };
    final CatalogManagementService service = new CatalogManagementService(repo, events, tx);

    @Test
    void everyChangeIsPublished() {
        CatalogEntry created = service.create(new CreateEntryCommand("bulk", "d", new BigDecimal("2"), null));
        service.patch(created.id(), new PatchEntryCommand(null, "new", new BigDecimal("3"), false));
        service.replace(created.id(), new CreateEntryCommand("bulk-2", null, new BigDecimal("4"), null));
        service.delete(created.id());

        assertThat(published).containsExactly(
                "changed:bulk:2", "changed:bulk:3", "changed:bulk-2:4", "deleted:" + created.id());
        assertThat(created.active()).isTrue();
    }

    @Test
    void patchChangesOnlyGivenFields() {
        CatalogEntry created = service.create(new CreateEntryCommand("p", "desc", BigDecimal.ONE, true));

        CatalogEntry patched = service.patch(created.id(), new PatchEntryCommand("p2", null, null, false));

        assertThat(patched.name()).isEqualTo("p2");
        assertThat(patched.description()).isEqualTo("desc");
        assertThat(patched.pricePerMessage()).isEqualByComparingTo("1");
        assertThat(patched.active()).isFalse();
        assertThat(service.get(created.id()).name()).isEqualTo("p2");
        assertThat(service.list(0, 10)).hasSize(1);
        assertThat(service.count()).isEqualTo(1);
    }

    @Test
    void namesAreUnique() {
        service.create(new CreateEntryCommand("taken", null, BigDecimal.ONE, null));
        CatalogEntry other = service.create(new CreateEntryCommand("other", null, BigDecimal.ONE, null));

        assertThatThrownBy(() -> service.create(new CreateEntryCommand("taken", null, BigDecimal.ONE, null)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.patch(other.id(), new PatchEntryCommand("taken", null, null, null)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.replace(other.id(),
                new CreateEntryCommand("taken", null, BigDecimal.ONE, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void missingEntryIsNotFound() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(NotFoundException.class);
        assertThat(published).isEmpty();
    }

    @Test
    void domainGuardsItsInvariants() {
        assertThatThrownBy(() -> CatalogEntry.create(" ", null, BigDecimal.ONE, null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> CatalogEntry.create("x".repeat(129), null, BigDecimal.ONE, null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> CatalogEntry.create("ok", null, BigDecimal.ZERO, null))
                .isInstanceOf(BusinessException.class);
        assertThat(published).isEmpty();
    }

    static final class InMemoryRepository implements CatalogEntryRepository {

        final Map<UUID, CatalogEntry> rows = new LinkedHashMap<>();

        @Override
        public Optional<CatalogEntry> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public boolean existsById(UUID id) {
            return rows.containsKey(id);
        }

        @Override
        public boolean existsByName(String name) {
            return rows.values().stream().anyMatch(e -> e.name().equals(name));
        }

        @Override
        public CatalogEntry save(CatalogEntry entry) {
            rows.put(entry.id(), entry);
            return entry;
        }

        @Override
        public void deleteById(UUID id) {
            rows.remove(id);
        }

        @Override
        public List<CatalogEntry> findPage(int page, int size) {
            return rows.values().stream().skip((long) page * size).limit(size).toList();
        }

        @Override
        public long count() {
            return rows.size();
        }
    }
}
