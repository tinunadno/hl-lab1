package com.example.spamer.notification.application.service;

import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.notification.application.port.in.QueryNotificationsUseCase;
import com.example.spamer.notification.application.port.in.ReceiveNotificationUseCase;
import com.example.spamer.notification.application.port.out.NotificationDelivery;
import com.example.spamer.notification.application.port.out.NotificationRepository;
import com.example.spamer.notification.application.port.out.TransactionRunner;
import com.example.spamer.notification.domain.Notification;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class NotificationService implements ReceiveNotificationUseCase, QueryNotificationsUseCase {

    private final NotificationRepository repo;
    private final NotificationDelivery delivery;
    private final TransactionRunner tx;
    private final Clock clock;

    public NotificationService(NotificationRepository repo, NotificationDelivery delivery,
                               TransactionRunner tx, Clock clock) {
        this.repo = repo;
        this.delivery = delivery;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public boolean receive(IncomingNotification in) {
        Notification notification = Notification.received(in.eventId(), in.userId(), in.type(),
                in.title(), in.message(), in.source(),
                in.occurredAt() != null ? in.occurredAt() : clock.instant());
        boolean isNew = tx.inTransaction(() -> repo.insertIfAbsent(notification));
        if (isNew) {
            delivery.deliver(notification);
        }
        return isNew;
    }

    @Override
    public List<Notification> list(NotificationQuery q, CurrentUser actor) {
        UUID owner = visibleOwner(q.userId(), actor);
        return tx.readOnly(() -> repo.findPage(owner, q.unreadOnly(), q.page(), q.size()));
    }

    @Override
    public long count(NotificationQuery q, CurrentUser actor) {
        UUID owner = visibleOwner(q.userId(), actor);
        return tx.readOnly(() -> repo.count(owner, q.unreadOnly()));
    }

    @Override
    public long unreadCount(CurrentUser actor) {
        UUID self = self(actor);
        return tx.readOnly(() -> repo.count(self, true));
    }

    @Override
    public Notification markRead(UUID id, CurrentUser actor) {
        return tx.inTransaction(() -> {
            Notification n = repo.findById(id).orElseThrow(() -> NotFoundException.of("Notification", id));
            if (!actor.isSupervisor() && !actor.owns(n.userId())) {
                throw new ForbiddenException("You can only read your own notifications");
            }
            n.markRead(clock.instant());
            return repo.save(n);
        });
    }

    /** Чьи уведомления показать. Не-супервайзер не может подсмотреть чужие. */
    static UUID visibleOwner(UUID requested, CurrentUser actor) {
        if (actor.isSupervisor()) {
            return requested;
        }
        UUID self = self(actor);
        if (requested != null && !requested.equals(self)) {
            throw new ForbiddenException("You can only view your own notifications");
        }
        return self;
    }

    private static UUID self(CurrentUser actor) {
        if (actor.id() == null) {
            throw new ForbiddenException("Token does not belong to a user");
        }
        return actor.id();
    }
}
