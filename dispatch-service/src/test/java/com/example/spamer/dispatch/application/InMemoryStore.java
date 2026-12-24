package com.example.spamer.dispatch.application;

import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.PendingRefund;
import com.example.spamer.dispatch.domain.SpamLog;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Простые реализации портов в памяти для модульных тестов сценариев. */
final class InMemoryStore {

    static final TransactionRunner TX = new TransactionRunner() {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T readOnly(Supplier<T> work) {
            return work.get();
        }
    };

    private InMemoryStore() {
    }

    static final class Logs implements SpamLogRepository {

        final Map<UUID, SpamLog> rows = new LinkedHashMap<>();

        @Override
        public SpamLog save(SpamLog log) {
            rows.put(log.id(), log);
            return log;
        }

        @Override
        public Optional<SpamLog> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public boolean existsById(UUID id) {
            return rows.containsKey(id);
        }

        @Override
        public void deleteById(UUID id) {
            rows.remove(id);
        }

        @Override
        public List<SpamLog> findPage(int page, int size, UUID owner) {
            return owned(owner).stream().skip((long) page * size).limit(size).toList();
        }

        @Override
        public long count(UUID owner) {
            return owned(owner).size();
        }

        @Override
        public List<SpamLog> feed(UUID cursor, int limit, UUID owner) {
            return owned(owner).stream()
                    .sorted(Comparator.comparing(SpamLog::id))
                    .filter(l -> cursor == null || l.id().compareTo(cursor) > 0)
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<PendingRefund> findPendingRefunds(int limit) {
            return rows.values().stream()
                    .filter(SpamLog::refundPending)
                    .limit(limit)
                    .map(l -> new PendingRefund(l.id(), l.userId(), l.operationId()))
                    .toList();
        }

        private List<SpamLog> owned(UUID owner) {
            return rows.values().stream().filter(l -> owner == null || owner.equals(l.userId())).toList();
        }
    }
}
