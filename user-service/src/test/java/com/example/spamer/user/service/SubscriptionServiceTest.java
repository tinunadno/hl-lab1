package com.example.spamer.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.application.port.in.SubscribeUseCase.SubscribeCommand;
import com.example.spamer.user.application.port.out.CatalogReplica;
import com.example.spamer.user.application.port.out.NotificationSender;
import com.example.spamer.user.application.port.out.ReactiveTransactions;
import com.example.spamer.user.application.port.out.SubscriptionRepository;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.application.service.SubscriptionService;
import com.example.spamer.user.domain.CatalogServiceRef;
import com.example.spamer.user.domain.Role;
import com.example.spamer.user.domain.User;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** Сценарий подписки на моках портов: без базы, без Kafka, без Spring. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionServiceTest {

    @Mock CatalogReplica catalog;
    @Mock UserRepository users;
    @Mock SubscriptionRepository subscriptions;
    @Mock NotificationSender notifications;

    final ReactiveTransactions tx = new ReactiveTransactions() {
        @Override
        public <T> Mono<T> inTransaction(Mono<T> work) {
            return work;
        }
    };
    final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    SubscriptionService service;

    UUID userId = UUID.randomUUID();
    UUID serviceId = UUID.randomUUID();
    SubscribeCommand request = new SubscribeCommand(userId, serviceId, BigDecimal.TEN);
    CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

    @BeforeEach
    void setUp() {
        service = new SubscriptionService(catalog, users, subscriptions, notifications, tx, clock);
        when(notifications.send(any())).thenReturn(Mono.empty());
        when(users.findById(userId)).thenReturn(Mono.just(User.restore(userId, "u", "u@e.com",
                Role.USER_FREE, "hash", BigDecimal.ZERO, clock.instant(), null)));
    }

    @Test
    void writesSubscriptionPromotesAndNotifies() {
        when(catalog.find(serviceId)).thenReturn(Mono.just(new CatalogServiceRef(serviceId, "bulk", true)));
        when(subscriptions.insertIfAbsent(any())).thenReturn(Mono.just(true));
        when(subscriptions.promoteFreeToPro(userId)).thenReturn(Mono.empty());

        StepVerifier.create(service.subscribe(request, supervisor))
                .assertNext(s -> {
                    assertThat(s.userId()).isEqualTo(userId);
                    assertThat(s.discountPercent()).isEqualByComparingTo("10");
                    assertThat(s.subscribedAt()).isEqualTo(clock.instant());
                })
                .verifyComplete();

        verify(subscriptions).promoteFreeToPro(userId);
        verify(notifications).send(any());
    }

    @Test
    void duplicateSubscriptionConflicts() {
        when(catalog.find(serviceId)).thenReturn(Mono.just(new CatalogServiceRef(serviceId, "bulk", true)));
        when(subscriptions.insertIfAbsent(any())).thenReturn(Mono.just(false));

        StepVerifier.create(service.subscribe(request, supervisor))
                .expectError(ConflictException.class)
                .verify();

        verify(subscriptions, never()).promoteFreeToPro(any());
        verify(notifications, never()).send(any());
    }

    @Test
    void unknownServiceIsNotFoundAndInactiveIsRejected() {
        when(catalog.find(serviceId)).thenReturn(Mono.empty());
        StepVerifier.create(service.subscribe(request, supervisor))
                .expectError(NotFoundException.class)
                .verify();

        when(catalog.find(serviceId)).thenReturn(Mono.just(new CatalogServiceRef(serviceId, "old", false)));
        StepVerifier.create(service.subscribe(request, supervisor))
                .expectError(BusinessException.class)
                .verify();

        verify(subscriptions, never()).insertIfAbsent(any());
    }

    @Test
    void forbiddenRequestNeverReachesData() {
        CurrentUser stranger = new CurrentUser(UUID.randomUUID(), "x", "USER_FREE");

        StepVerifier.create(service.subscribe(request, stranger))
                .expectError(ForbiddenException.class)
                .verify();

        verify(catalog, never()).find(any());
    }

    @Test
    void clientIsSubscribedAsThemselvesWithoutDiscount() {
        CurrentUser client = new CurrentUser(userId, "me", "USER_PRO");

        SubscribeCommand effective = SubscriptionService.authorize(
                new SubscribeCommand(null, serviceId, null), client);

        assertThat(effective.userId()).isEqualTo(userId);
        assertThat(effective.discountPercent()).isEqualByComparingTo("0");
    }

    @Test
    void clientCannotGrantDiscountOrSubscribeOthers() {
        CurrentUser client = new CurrentUser(userId, "me", "USER_FREE");

        assertThatThrownBy(() -> SubscriptionService.authorize(request, client))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> SubscriptionService.authorize(
                new SubscribeCommand(UUID.randomUUID(), serviceId, null), client))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> SubscriptionService.authorize(
                new SubscribeCommand(null, serviceId, null),
                new CurrentUser(null, "dispatch-service", "SERVICE")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void supervisorMustNameUserAndKeepsDiscount() {
        assertThat(SubscriptionService.authorize(request, supervisor)).isSameAs(request);
        assertThatThrownBy(() -> SubscriptionService.authorize(
                new SubscribeCommand(null, serviceId, null), supervisor))
                .isInstanceOf(BusinessException.class);
    }
}
