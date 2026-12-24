package com.example.spamer.user.application.port.out;

import com.example.spamer.user.domain.Subscription;
import java.util.UUID;
import reactor.core.publisher.Mono;

public interface SubscriptionRepository {

    /** @return {@code false}, если такая подписка уже есть */
    Mono<Boolean> insertIfAbsent(Subscription subscription);

    /** Подписка снимает ограничения бесплатного тарифа: USER_FREE становится USER_PRO. */
    Mono<Void> promoteFreeToPro(UUID userId);
}
