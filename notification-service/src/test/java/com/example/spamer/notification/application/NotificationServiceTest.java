package com.example.spamer.notification.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.notification.application.port.in.QueryNotificationsUseCase.NotificationQuery;
import com.example.spamer.notification.application.port.in.ReceiveNotificationUseCase.IncomingNotification;
import com.example.spamer.notification.application.port.out.NotificationRepository;
import com.example.spamer.notification.application.port.out.TransactionRunner;
import com.example.spamer.notification.application.service.NotificationService;
import com.example.spamer.notification.domain.Notification;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    final Map<UUID, Notification> rows = new LinkedHashMap<>();
    final List<Notification> delivered = new ArrayList<>();
    final Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
    final NotificationService service = new NotificationService(new Repo(), delivered::add, new Tx(), clock);

    final UUID alice = UUID.randomUUID();
    final UUID bob = UUID.randomUUID();
    final CurrentUser aliceActor = new CurrentUser(alice, "alice", "USER_FREE");
    final CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

    private IncomingNotification incoming(UUID eventId, UUID user, Instant at) {
        return new IncomingNotification(eventId, user, "SPAM_SENT", "t", "m", "dispatch-service", at);
    }

    @Test
    void duplicateDeliveryIsStoredAndDeliveredOnce() {
        UUID eventId = UUID.randomUUID();
        assertThat(service.receive(incoming(eventId, alice, null))).isTrue();
        assertThat(service.receive(incoming(eventId, alice, null))).isFalse();

        assertThat(rows).hasSize(1);
        assertThat(delivered).hasSize(1);
        assertThat(rows.get(eventId).createdAt()).isEqualTo(clock.instant());
    }

    @Test
    void userSeesOnlyOwnNotificationsAndSupervisorSeesAll() {
        service.receive(incoming(UUID.randomUUID(), alice, Instant.parse("2026-01-01T10:00:00Z")));
        service.receive(incoming(UUID.randomUUID(), alice, Instant.parse("2026-01-01T11:00:00Z")));
        service.receive(incoming(UUID.randomUUID(), bob, Instant.parse("2026-01-01T09:00:00Z")));

        List<Notification> mine = service.list(new NotificationQuery(null, false, 0, 10), aliceActor);
        assertThat(mine).hasSize(2).allMatch(n -> n.userId().equals(alice));
        assertThat(mine.get(0).createdAt()).isAfter(mine.get(1).createdAt());

        assertThatThrownBy(() -> service.list(new NotificationQuery(bob, false, 0, 10), aliceActor))
                .isInstanceOf(ForbiddenException.class);

        assertThat(service.count(new NotificationQuery(null, false, 0, 10), supervisor)).isEqualTo(3);
        assertThat(service.list(new NotificationQuery(bob, false, 0, 10), supervisor)).hasSize(1);
    }

    @Test
    void markReadIsIdempotentAndOwnerOnly() {
        UUID eventId = UUID.randomUUID();
        service.receive(incoming(eventId, alice, null));
        assertThat(service.unreadCount(aliceActor)).isEqualTo(1);

        Notification read = service.markRead(eventId, aliceActor);
        assertThat(read.isRead()).isTrue();
        assertThat(service.markRead(eventId, aliceActor).readAt()).isEqualTo(read.readAt());
        assertThat(service.unreadCount(aliceActor)).isZero();

        CurrentUser bobActor = new CurrentUser(bob, "bob", "USER_FREE");
        assertThatThrownBy(() -> service.markRead(eventId, bobActor)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.markRead(UUID.randomUUID(), aliceActor))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void serviceTokenWithoutUserCannotListOwn() {
        CurrentUser service = new CurrentUser(null, "dispatch-service", "SERVICE");
        assertThatThrownBy(() -> this.service.unreadCount(service)).isInstanceOf(ForbiddenException.class);
    }

    final class Repo implements NotificationRepository {

        @Override
        public boolean insertIfAbsent(Notification n) {
            return rows.putIfAbsent(n.id(), n) == null;
        }

        @Override
        public Optional<Notification> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public Notification save(Notification n) {
            rows.put(n.id(), n);
            return n;
        }

        @Override
        public List<Notification> findPage(UUID userId, boolean unreadOnly, int page, int size) {
            return filtered(userId, unreadOnly).stream()
                    .sorted(Comparator.comparing(Notification::createdAt).reversed())
                    .skip((long) page * size).limit(size).toList();
        }

        @Override
        public long count(UUID userId, boolean unreadOnly) {
            return filtered(userId, unreadOnly).size();
        }

        private List<Notification> filtered(UUID userId, boolean unreadOnly) {
            return rows.values().stream()
                    .filter(n -> userId == null || n.userId().equals(userId))
                    .filter(n -> !unreadOnly || !n.isRead())
                    .toList();
        }
    }

    static final class Tx implements TransactionRunner {

        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T readOnly(Supplier<T> work) {
            return work.get();
        }
    }
}
