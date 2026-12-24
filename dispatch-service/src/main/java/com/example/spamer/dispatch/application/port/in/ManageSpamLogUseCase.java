package com.example.spamer.dispatch.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.domain.SpamLog;
import com.example.spamer.dispatch.domain.SpamStatus;
import java.util.List;
import java.util.UUID;

/** Журнал рассылок. Супервайзер видит всё, клиент — только свои записи. */
public interface ManageSpamLogUseCase {

    SpamLog create(SpamLogCommand command);

    SpamLog get(UUID id, CurrentUser actor);

    List<SpamLog> list(int page, int size, CurrentUser actor);

    long count(CurrentUser actor);

    FeedPage<SpamLog> feed(UUID cursor, int size, CurrentUser actor);

    SpamLog replace(UUID id, SpamLogCommand command);

    SpamLog patch(UUID id, PatchSpamLogCommand command);

    void delete(UUID id);

    record SpamLogCommand(UUID userId, String victimContact, String messageBody, SpamStatus status) {
    }

    record PatchSpamLogCommand(String victimContact, String messageBody, SpamStatus status) {
    }

    /** Страница ленты: {@code nextCursor == null} — дальше записей нет. */
    record FeedPage<T>(List<T> items, String nextCursor) {
    }
}
