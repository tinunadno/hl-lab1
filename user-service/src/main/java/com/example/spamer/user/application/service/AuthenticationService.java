package com.example.spamer.user.application.service;

import com.example.spamer.user.application.InvalidCredentialsException;
import com.example.spamer.user.application.port.in.AuthToken;
import com.example.spamer.user.application.port.in.AuthenticateUseCase;
import com.example.spamer.user.application.port.out.PasswordHasher;
import com.example.spamer.user.application.port.out.TokenIssuer;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.domain.User;
import java.util.Optional;
import reactor.core.publisher.Mono;

/** Проверяет пароль по BCrypt-хэшу и выдаёт JWT. */
public class AuthenticationService implements AuthenticateUseCase {

    private final UserRepository users;
    private final PasswordHasher passwords;
    private final TokenIssuer tokens;

    public AuthenticationService(UserRepository users, PasswordHasher passwords, TokenIssuer tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Override
    public Mono<AuthToken> login(String username, String password) {
        return users.findByUsername(username)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                // пароль проверяется и для несуществующего имени, чтобы время ответа не выдавало,
                // какие имена заняты
                .flatMap(user -> passwords.matches(password, user.map(User::passwordHash).orElse(null))
                        .flatMap(ok -> ok && user.isPresent()
                                ? Mono.just(tokens.issue(user.get()))
                                : Mono.<AuthToken>error(new InvalidCredentialsException())));
    }
}
