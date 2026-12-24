package com.example.spamer.user.application.port.out;

import reactor.core.publisher.Mono;

public interface PasswordHasher {

    Mono<String> hash(String rawPassword);

    /** {@code hash == null} — пользователя нет; сравнение всё равно выполняется ради равного времени ответа. */
    Mono<Boolean> matches(String rawPassword, String hash);
}
