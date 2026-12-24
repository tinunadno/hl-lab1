package com.example.spamer.user.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Пользователь. Пароль хранится только как BCrypt-хэш и наружу не отдаётся: в ответах
 * API этого поля нет. Ограничения на длину и формат полей проверяются при сохранении
 * (Bean Validation на сущности хранения), а здесь — правила предметной области.
 */
public final class User {

    private final UUID id;
    private String username;
    private String email;
    private Role role;
    private String passwordHash;
    private BigDecimal balance;
    private final Instant createdAt;
    private Instant updatedAt;

    private User(UUID id, String username, String email, Role role, String passwordHash,
                 BigDecimal balance, Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = username;
        this.email = email;
        this.role = role;
        this.passwordHash = passwordHash;
        this.balance = balance == null ? BigDecimal.ZERO : balance;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static User register(String username, String email, Role role, BigDecimal balance,
                                String passwordHash, Instant now) {
        return new User(UUID.randomUUID(), username, email, role, passwordHash, balance, now, null);
    }

    public static User restore(UUID id, String username, String email, Role role,
                               String passwordHash, BigDecimal balance,
                               Instant createdAt, Instant updatedAt) {
        return new User(id, username, email, role, passwordHash, balance, createdAt, updatedAt);
    }

    public void rename(String newUsername) {
        this.username = newUsername;
    }

    public void changeEmail(String newEmail) {
        this.email = newEmail;
    }

    public void changeRole(Role newRole) {
        this.role = newRole;
    }

    public void changeBalance(BigDecimal newBalance) {
        this.balance = newBalance == null ? BigDecimal.ZERO : newBalance;
    }

    public void changePasswordHash(String newHash) {
        this.passwordHash = newHash;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public String username() {
        return username;
    }

    public String email() {
        return email;
    }

    public Role role() {
        return role;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public BigDecimal balance() {
        return balance;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
