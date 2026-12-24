package com.example.spamer.user.application.port.in;

import reactor.core.publisher.Mono;

public interface AuthenticateUseCase {

    /** Проверить пароль и выдать токен; при неудаче — {@code InvalidCredentialsException}. */
    Mono<AuthToken> login(String username, String password);
}
