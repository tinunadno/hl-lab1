package com.example.spamer.notification.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.notification.domain.Notification;
import java.util.List;
import java.util.UUID;

/** Пользователь видит свои уведомления; супервайзер — любые, с фильтром по пользователю. */
public interface QueryNotificationsUseCase {

    List<Notification> list(NotificationQuery query, CurrentUser actor);

    long count(NotificationQuery query, CurrentUser actor);

    long unreadCount(CurrentUser actor);

    Notification markRead(UUID id, CurrentUser actor);

    /** {@code userId == null} — для супервайзера «все пользователи», для остальных — «я». */
    record NotificationQuery(UUID userId, boolean unreadOnly, int page, int size) {
    }
}
