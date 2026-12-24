package com.example.spamer.user.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Списание и возврат денег. Обе операции идемпотентны по {@code operationId}: повтор того же
 * запроса (сеть, повторная доставка из Kafka) не спишет и не вернёт деньги дважды.
 */
public interface BalanceUseCase {

    /** @return баланс после списания */
    Mono<BigDecimal> debit(UUID userId, UUID operationId, BigDecimal amount);

    Mono<RefundOutcome> refund(UUID userId, UUID operationId);

    /**
     * @param balance     баланс после операции
     * @param refundedNow {@code true}, если деньги вернулись именно этим вызовом
     */
    record RefundOutcome(BigDecimal balance, boolean refundedNow) {
    }
}
