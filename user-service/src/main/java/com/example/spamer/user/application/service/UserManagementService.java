package com.example.spamer.user.application.service;

import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.application.port.in.CreateUserCommand;
import com.example.spamer.user.application.port.in.ManageUsersUseCase;
import com.example.spamer.user.application.port.in.PatchUserCommand;
import com.example.spamer.user.application.port.out.NotificationSender;
import com.example.spamer.user.application.port.out.NotificationSender.Kind;
import com.example.spamer.user.application.port.out.NotificationSender.Notification;
import com.example.spamer.user.application.port.out.PasswordHasher;
import com.example.spamer.user.application.port.out.ReactiveTransactions;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.domain.Role;
import com.example.spamer.user.domain.User;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class UserManagementService implements ManageUsersUseCase {

    private final UserRepository users;
    private final PasswordHasher passwords;
    private final NotificationSender notifications;
    private final ReactiveTransactions tx;
    private final Clock clock;

    public UserManagementService(UserRepository users, PasswordHasher passwords,
                                 NotificationSender notifications, ReactiveTransactions tx,
                                 Clock clock) {
        this.users = users;
        this.passwords = passwords;
        this.notifications = notifications;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public Mono<User> create(CreateUserCommand cmd) {
        Mono<User> created = ensureUsernameFree(cmd.username())
                .then(ensureEmailFree(cmd.email()))
                .then(passwords.hash(cmd.password()))
                .flatMap(hash -> users.insert(User.register(cmd.username(), cmd.email(), cmd.role(),
                        cmd.balance(), hash, clock.instant())));
        return tx.inTransaction(created)
                .flatMap(user -> notifications.send(new Notification(user.id(), Kind.USER_CREATED,
                                "Добро пожаловать",
                                "Учётная запись " + user.username() + " создана, роль " + user.role()))
                        .thenReturn(user));
    }

    @Override
    public Mono<User> get(UUID id, CurrentUser actor) {
        if (!actor.canSeeEveryone() && !actor.owns(id)) {
            return Mono.error(new ForbiddenException("You can only view your own profile"));
        }
        return find(id);
    }

    @Override
    public Mono<User> me(CurrentUser actor) {
        if (actor.id() == null) {
            return Mono.error(new ForbiddenException("Token does not belong to a user"));
        }
        return find(actor.id());
    }

    @Override
    public Flux<User> list(int page, int size) {
        return users.findPage(page, size);
    }

    @Override
    public Mono<Long> count() {
        return users.count();
    }

    @Override
    public Mono<User> replace(UUID id, CreateUserCommand cmd) {
        return tx.inTransaction(find(id).flatMap(u -> {
            Mono<Void> usernameCheck = u.username().equals(cmd.username())
                    ? Mono.empty() : ensureUsernameFree(cmd.username());
            Mono<Void> emailCheck = u.email().equals(cmd.email())
                    ? Mono.empty() : ensureEmailFree(cmd.email());
            return usernameCheck.then(emailCheck)
                    .then(passwords.hash(cmd.password()))
                    .flatMap(hash -> {
                        u.rename(cmd.username());
                        u.changeEmail(cmd.email());
                        u.changeRole(cmd.role());
                        u.changeBalance(cmd.balance());
                        u.changePasswordHash(hash);
                        return saveUpdated(u);
                    });
        }));
    }

    @Override
    public Mono<User> patch(UUID id, PatchUserCommand cmd, CurrentUser actor) {
        if (!actor.isSupervisor()) {
            if (!actor.owns(id)) {
                return Mono.error(new ForbiddenException("You can only change your own profile"));
            }
            if (cmd.touchesPrivilegedFields()) {
                return Mono.error(new ForbiddenException(
                        "Only a supervisor can change username, role or balance"));
            }
        }
        return tx.inTransaction(find(id).flatMap(u -> {
            boolean newUsername = cmd.username() != null && !cmd.username().equals(u.username());
            boolean newEmail = cmd.email() != null && !cmd.email().equals(u.email());
            Mono<Void> usernameCheck = newUsername ? ensureUsernameFree(cmd.username()) : Mono.empty();
            Mono<Void> emailCheck = newEmail ? ensureEmailFree(cmd.email()) : Mono.empty();
            Mono<String> newHash = cmd.password() != null
                    ? passwords.hash(cmd.password())
                    : Mono.just(u.passwordHash());
            return usernameCheck.then(emailCheck).then(newHash).flatMap(hash -> {
                if (cmd.username() != null) {
                    u.rename(cmd.username());
                }
                if (cmd.email() != null) {
                    u.changeEmail(cmd.email());
                }
                if (cmd.role() != null) {
                    u.changeRole(cmd.role());
                }
                if (cmd.balance() != null) {
                    u.changeBalance(cmd.balance());
                }
                u.changePasswordHash(hash);
                return saveUpdated(u);
            });
        }));
    }

    @Override
    public Mono<Void> delete(UUID id, CurrentUser actor) {
        if (actor.owns(id)) {
            return Mono.error(new ForbiddenException("A supervisor cannot delete their own account"));
        }
        return tx.inTransaction(find(id).flatMap(u -> users.delete(u.id())));
    }

    @Override
    public Mono<Boolean> ensureSupervisor(String username, String password, String email) {
        return users.existsWithRole(Role.SUPERVISOR).flatMap(exists -> exists
                ? Mono.just(false)
                : passwords.hash(password)
                        .flatMap(hash -> users.insert(User.register(username, email, Role.SUPERVISOR,
                                BigDecimal.ZERO, hash, clock.instant())))
                        .thenReturn(true));
    }

    private Mono<User> find(UUID id) {
        return users.findById(id)
                .switchIfEmpty(Mono.error(() -> NotFoundException.of("User", id)));
    }

    private Mono<User> saveUpdated(User u) {
        u.touch(clock.instant());
        return users.update(u);
    }

    private Mono<Void> ensureUsernameFree(String username) {
        return users.existsByUsername(username).flatMap(taken -> taken
                ? Mono.<Void>error(new ConflictException("Username already taken: " + username))
                : Mono.<Void>empty());
    }

    private Mono<Void> ensureEmailFree(String email) {
        return users.existsByEmail(email).flatMap(taken -> taken
                ? Mono.<Void>error(new ConflictException("Email already registered: " + email))
                : Mono.<Void>empty());
    }
}
