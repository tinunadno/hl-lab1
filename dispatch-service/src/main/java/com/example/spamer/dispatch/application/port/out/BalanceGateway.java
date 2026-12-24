package com.example.spamer.dispatch.application.port.out;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Деньги и пользователи живут в user-service. Списание синхронное: ответ «хватает ли денег»
 * нужен до отправки. Недоступность сервиса — {@code DependencyUnavailableException}.
 */
public interface BalanceGateway {

    /** @return баланс после списания */
    BigDecimal debit(UUID userId, UUID operationId, BigDecimal amount);

    /** {@code NotFoundException}, если пользователя нет. */
    void ensureUserExists(UUID userId);
}
