package com.example.spamer.user.application.port.out;

import com.example.spamer.user.domain.Role;
import com.example.spamer.user.domain.User;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserRepository {

    Mono<User> findById(UUID id);

    Mono<User> findByUsername(String username);

    Mono<Boolean> existsByUsername(String username);

    Mono<Boolean> existsByEmail(String email);

    Mono<Boolean> existsWithRole(Role role);

    /** Сохранить нового; при нарушении ограничений полей — {@code ConstraintViolationException}. */
    Mono<User> insert(User user);

    Mono<User> update(User user);

    Mono<Void> delete(UUID id);

    Flux<User> findPage(int page, int size);

    Mono<Long> count();
}
