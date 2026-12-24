package com.example.spamer.user.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.domain.Subscription;
import java.math.BigDecimal;
import java.util.UUID;
import reactor.core.publisher.Mono;

public interface SubscribeUseCase {

    /**
     * Супервайзер подписывает любого пользователя и может дать скидку. Клиент подписывает
     * только себя и без скидки.
     */
    Mono<Subscription> subscribe(SubscribeCommand command, CurrentUser actor);

    record SubscribeCommand(UUID userId, UUID serviceId, BigDecimal discountPercent) {
    }
}
