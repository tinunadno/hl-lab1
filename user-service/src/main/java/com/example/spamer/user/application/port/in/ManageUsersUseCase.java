package com.example.spamer.user.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.domain.User;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Сценарии работы с пользователями. Реактивные: сервис построен на WebFlux и R2DBC. */
public interface ManageUsersUseCase {

    /** Создание; что вызывать его может только супервайзер, проверяет web-адаптер. */
    Mono<User> create(CreateUserCommand command);

    /** Супервайзер и другие сервисы видят любого пользователя, остальные только себя. */
    Mono<User> get(UUID id, CurrentUser actor);

    Mono<User> me(CurrentUser actor);

    Flux<User> list(int page, int size);

    Mono<Long> count();

    Mono<User> replace(UUID id, CreateUserCommand command);

    /** Супервайзер меняет любые поля, владелец профиля — только email и пароль. */
    Mono<User> patch(UUID id, PatchUserCommand command, CurrentUser actor);

    Mono<Void> delete(UUID id, CurrentUser actor);

    /**
     * Создать первого супервайзера, если в системе нет ни одного.
     *
     * @return {@code true}, если супервайзер создан сейчас
     */
    Mono<Boolean> ensureSupervisor(String username, String password, String email);
}
