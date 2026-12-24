package com.example.spamer.user.application.port.out;

import java.math.BigDecimal;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Журнал денежных операций и атомарные изменения баланса. Каждая операция — одна строка с
 * уникальным {@code operationId}: на этом держится идемпотентность.
 */
public interface BalanceLedger {

    String CHARGED = "CHARGED";
    String REFUNDED = "REFUNDED";

    /** @return {@code true}, если операция записана впервые */
    Mono<Boolean> recordOperation(UUID operationId, UUID userId, BigDecimal amount, String status);

    /** Атомарно уменьшить баланс, если денег хватает. @return {@code false}, если не хватает */
    Mono<Boolean> charge(UUID userId, BigDecimal amount);

    Mono<String> statusOf(UUID operationId);

    /** Перевести CHARGED → REFUNDED. @return {@code true}, если перевод произошёл сейчас */
    Mono<Boolean> markRefunded(UUID operationId, UUID userId);

    /** Вернуть пользователю сумму операции. */
    Mono<Void> returnAmount(UUID userId, UUID operationId);
}
