package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.domain.Role;
import com.example.spamer.user.domain.User;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Реализация порта пользователей на R2DBC с проверкой сущности перед записью. */
@Component
@RequiredArgsConstructor
public class R2dbcUserRepository implements UserRepository {

    private final UserR2dbcRepository repo;
    private final R2dbcEntityTemplate template;
    private final Validator validator;

    @Override
    public Mono<User> findById(UUID id) {
        return repo.findById(id).map(R2dbcUserRepository::toDomain);
    }

    @Override
    public Mono<User> findByUsername(String username) {
        return repo.findByUsername(username).map(R2dbcUserRepository::toDomain);
    }

    @Override
    public Mono<Boolean> existsByUsername(String username) {
        return repo.existsByUsername(username);
    }

    @Override
    public Mono<Boolean> existsByEmail(String email) {
        return repo.existsByEmail(email);
    }

    @Override
    public Mono<Boolean> existsWithRole(Role role) {
        return repo.existsWithRole(role.name());
    }

    @Override
    public Mono<User> insert(User user) {
        return Mono.defer(() -> template.insert(validated(toEntity(user))))
                .map(R2dbcUserRepository::toDomain);
    }

    @Override
    public Mono<User> update(User user) {
        return Mono.defer(() -> repo.save(validated(toEntity(user))))
                .map(R2dbcUserRepository::toDomain);
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return repo.deleteById(id);
    }

    @Override
    public Flux<User> findPage(int page, int size) {
        return repo.findAllBy(PageRequest.of(page, size, Sort.by("id")))
                .map(R2dbcUserRepository::toDomain);
    }

    @Override
    public Mono<Long> count() {
        return repo.count();
    }

    private UserEntity validated(UserEntity entity) {
        Set<ConstraintViolation<UserEntity>> violations = validator.validate(entity);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return entity;
    }

    static UserEntity toEntity(User u) {
        UserEntity e = new UserEntity();
        e.setId(u.id());
        e.setUsername(u.username());
        e.setEmail(u.email());
        e.setRole(u.role());
        e.setPasswordHash(u.passwordHash());
        e.setBalance(u.balance());
        e.setCreatedAt(toOffset(u.createdAt()));
        e.setUpdatedAt(toOffset(u.updatedAt()));
        return e;
    }

    static User toDomain(UserEntity e) {
        return User.restore(e.getId(), e.getUsername(), e.getEmail(), e.getRole(),
                e.getPasswordHash(), e.getBalance(), toInstant(e.getCreatedAt()),
                toInstant(e.getUpdatedAt()));
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
