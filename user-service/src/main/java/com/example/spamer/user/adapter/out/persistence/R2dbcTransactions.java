package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.application.port.out.ReactiveTransactions;
import org.springframework.stereotype.Component;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

/** Реактивная транзакция R2DBC: весь переданный конвейер выполняется в одной транзакции. */
@Component
public class R2dbcTransactions implements ReactiveTransactions {

    private final TransactionalOperator operator;

    public R2dbcTransactions(ReactiveTransactionManager manager) {
        this.operator = TransactionalOperator.create(manager);
    }

    @Override
    public <T> Mono<T> inTransaction(Mono<T> work) {
        return operator.transactional(work);
    }
}
