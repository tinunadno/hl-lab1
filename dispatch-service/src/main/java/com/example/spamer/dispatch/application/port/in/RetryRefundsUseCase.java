package com.example.spamer.dispatch.application.port.in;

public interface RetryRefundsUseCase {

    /** Повторить отправку команд возврата, которые Kafka ещё не подтвердила. @return сколько принято */
    int retryPending();
}
