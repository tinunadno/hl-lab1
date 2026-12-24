package com.example.spamer.notification.application.port.out;

import com.example.spamer.notification.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    /** @return {@code false}, если уведомление с таким id уже есть */
    boolean insertIfAbsent(Notification notification);

    Optional<Notification> findById(UUID id);

    Notification save(Notification notification);

    /** {@code userId == null} — все пользователи; новые первыми. */
    List<Notification> findPage(UUID userId, boolean unreadOnly, int page, int size);

    long count(UUID userId, boolean unreadOnly);
}
