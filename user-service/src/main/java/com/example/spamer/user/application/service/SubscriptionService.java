package com.example.spamer.user.application.service;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.application.port.in.SubscribeUseCase;
import com.example.spamer.user.application.port.out.CatalogReplica;
import com.example.spamer.user.application.port.out.NotificationSender;
import com.example.spamer.user.application.port.out.NotificationSender.Kind;
import com.example.spamer.user.application.port.out.NotificationSender.Notification;
import com.example.spamer.user.application.port.out.ReactiveTransactions;
import com.example.spamer.user.application.port.out.SubscriptionRepository;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.domain.CatalogServiceRef;
import com.example.spamer.user.domain.Subscription;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Подписка на сервис. Существование и активность сервиса проверяются по локальной копии
 * каталога, которую наполняют события из Kafka: сетевого вызова в catalog-service нет, и
 * подписка работает, даже когда каталог недоступен.
 */
public class SubscriptionService implements SubscribeUseCase {

    private final CatalogReplica catalog;
    private final UserRepository users;
    private final SubscriptionRepository subscriptions;
    private final NotificationSender notifications;
    private final ReactiveTransactions tx;
    private final Clock clock;

    public SubscriptionService(CatalogReplica catalog, UserRepository users,
                               SubscriptionRepository subscriptions, NotificationSender notifications,
                               ReactiveTransactions tx, Clock clock) {
        this.catalog = catalog;
        this.users = users;
        this.subscriptions = subscriptions;
        this.notifications = notifications;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public Mono<Subscription> subscribe(SubscribeCommand cmd, CurrentUser actor) {
        return Mono.fromCallable(() -> authorize(cmd, actor))
                .flatMap(effective -> catalog.find(effective.serviceId())
                        .switchIfEmpty(Mono.error(() -> NotFoundException.of("Service", effective.serviceId())))
                        .flatMap(service -> service.active()
                                ? write(effective, service)
                                : Mono.<Subscription>error(new BusinessException(
                                        "Service is not active: " + service.name()))));
    }

    /** Права проверяются до любых обращений к данным. */
    public static SubscribeCommand authorize(SubscribeCommand cmd, CurrentUser actor) {
        if (actor.isSupervisor()) {
            if (cmd.userId() == null) {
                throw new BusinessException("userId is required when a supervisor subscribes a user");
            }
            return cmd;
        }
        UUID self = actor.id();
        if (self == null || (cmd.userId() != null && !cmd.userId().equals(self))) {
            throw new ForbiddenException("You can only subscribe yourself");
        }
        if (cmd.discountPercent() != null && cmd.discountPercent().signum() != 0) {
            throw new ForbiddenException("Only a supervisor can grant a discount");
        }
        return new SubscribeCommand(self, cmd.serviceId(), BigDecimal.ZERO);
    }

    private Mono<Subscription> write(SubscribeCommand cmd, CatalogServiceRef service) {
        BigDecimal discount = cmd.discountPercent() != null ? cmd.discountPercent() : BigDecimal.ZERO;
        Subscription subscription = new Subscription(cmd.userId(), service.id(), clock.instant(), discount);
        Mono<Subscription> work = users.findById(cmd.userId())
                .switchIfEmpty(Mono.error(() -> NotFoundException.of("User", cmd.userId())))
                .then(subscriptions.insertIfAbsent(subscription))
                .flatMap(inserted -> inserted
                        ? subscriptions.promoteFreeToPro(cmd.userId())
                        : Mono.<Void>error(new ConflictException("Already subscribed to service: " + service.name())))
                .thenReturn(subscription);
        return tx.inTransaction(work)
                .flatMap(saved -> notifications.send(new Notification(saved.userId(),
                                Kind.SUBSCRIPTION_CREATED, "Подписка оформлена",
                                "Вы подписаны на сервис " + service.name() + ", скидка " + discount + "%"))
                        .thenReturn(saved));
    }
}
