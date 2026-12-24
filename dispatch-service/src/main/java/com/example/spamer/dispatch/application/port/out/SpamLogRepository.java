package com.example.spamer.dispatch.application.port.out;

import com.example.spamer.dispatch.domain.PendingRefund;
import com.example.spamer.dispatch.domain.SpamLog;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** {@code owner == null} в запросах — весь журнал, иначе записи одного пользователя. */
public interface SpamLogRepository {

    SpamLog save(SpamLog log);

    Optional<SpamLog> findById(UUID id);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    List<SpamLog> findPage(int page, int size, UUID owner);

    long count(UUID owner);

    /** Записи с id больше {@code cursor} (или с начала) по возрастанию id. */
    List<SpamLog> feed(UUID cursor, int limit, UUID owner);

    List<PendingRefund> findPendingRefunds(int limit);
}
