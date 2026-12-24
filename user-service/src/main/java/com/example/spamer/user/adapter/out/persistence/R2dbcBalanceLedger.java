package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.application.port.out.BalanceLedger;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Журнал {@code balance_operations} и атомарные UPDATE баланса. */
@Component
@RequiredArgsConstructor
public class R2dbcBalanceLedger implements BalanceLedger {

    private final DatabaseClient db;

    @Override
    public Mono<Boolean> recordOperation(UUID operationId, UUID userId, BigDecimal amount, String status) {
        return db.sql("""
                        INSERT INTO balance_operations (id, user_id, amount, status, created_at)
                        VALUES (:id, :userId, :amount, :status, now())
                        ON CONFLICT (id) DO NOTHING
                        """)
                .bind("id", operationId)
                .bind("userId", userId)
                .bind("amount", amount)
                .bind("status", status)
                .fetch().rowsUpdated()
                .map(rows -> rows > 0);
    }

    @Override
    public Mono<Boolean> charge(UUID userId, BigDecimal amount) {
        return db.sql("""
                        UPDATE users SET balance = balance - :amount, updated_at = now()
                        WHERE id = :userId AND balance >= :amount
                        """)
                .bind("amount", amount)
                .bind("userId", userId)
                .fetch().rowsUpdated()
                .map(rows -> rows > 0);
    }

    @Override
    public Mono<String> statusOf(UUID operationId) {
        return db.sql("SELECT status FROM balance_operations WHERE id = :id")
                .bind("id", operationId)
                .map((row, metadata) -> row.get("status", String.class))
                .one();
    }

    @Override
    public Mono<Boolean> markRefunded(UUID operationId, UUID userId) {
        return db.sql("""
                        UPDATE balance_operations SET status = 'REFUNDED'
                        WHERE id = :id AND user_id = :userId AND status = 'CHARGED'
                        """)
                .bind("id", operationId)
                .bind("userId", userId)
                .fetch().rowsUpdated()
                .map(rows -> rows > 0);
    }

    @Override
    public Mono<Void> returnAmount(UUID userId, UUID operationId) {
        return db.sql("""
                        UPDATE users
                        SET balance = balance + (SELECT amount FROM balance_operations WHERE id = :id),
                            updated_at = now()
                        WHERE id = :userId
                        """)
                .bind("id", operationId)
                .bind("userId", userId)
                .fetch().rowsUpdated()
                .then();
    }
}
