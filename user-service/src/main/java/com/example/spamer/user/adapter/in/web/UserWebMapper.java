package com.example.spamer.user.adapter.in.web;

import com.example.spamer.user.api.CreateUserRequest;
import com.example.spamer.user.api.PatchUserRequest;
import com.example.spamer.user.api.SubscriptionResponse;
import com.example.spamer.user.api.TokenResponse;
import com.example.spamer.user.api.UserResponse;
import com.example.spamer.user.api.UserRole;
import com.example.spamer.user.application.port.in.AuthToken;
import com.example.spamer.user.application.port.in.CreateUserCommand;
import com.example.spamer.user.application.port.in.PatchUserCommand;
import com.example.spamer.user.domain.Role;
import com.example.spamer.user.domain.Subscription;
import com.example.spamer.user.domain.User;

/**
 * Перевод между контрактом API (модуль {@code user-api}) и моделью приложения. Хэш пароля
 * сюда не попадает: в {@link UserResponse} такого поля нет.
 */
final class UserWebMapper {

    private UserWebMapper() {
    }

    static UserResponse toResponse(User u) {
        return new UserResponse(u.id(), u.username(), u.email(), toApi(u.role()), u.balance(),
                u.createdAt(), u.updatedAt());
    }

    static TokenResponse toResponse(AuthToken t) {
        return new TokenResponse(t.value(), "Bearer", t.expiresAt(), t.userId(), t.role().name());
    }

    static SubscriptionResponse toResponse(Subscription s) {
        return new SubscriptionResponse(s.userId(), s.serviceId(), s.subscribedAt(), s.discountPercent());
    }

    static CreateUserCommand toCommand(CreateUserRequest r) {
        return new CreateUserCommand(r.username(), r.email(), toDomain(r.role()), r.balance(), r.password());
    }

    static PatchUserCommand toCommand(PatchUserRequest r) {
        return new PatchUserCommand(r.username(), r.email(), toDomain(r.role()), r.balance(), r.password());
    }

    static Role toDomain(UserRole role) {
        return role == null ? null : Role.valueOf(role.name());
    }

    static UserRole toApi(Role role) {
        return role == null ? null : UserRole.valueOf(role.name());
    }
}
