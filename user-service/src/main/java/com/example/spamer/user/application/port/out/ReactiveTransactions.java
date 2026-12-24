package com.example.spamer.user.application.port.out;

import reactor.core.publisher.Mono;

/** Граница реактивной транзакции. */
public interface ReactiveTransactions {

    <T> Mono<T> inTransaction(Mono<T> work);
}
