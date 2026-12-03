package com.example.spamer.user.mapper;

import com.example.spamer.user.api.UserResponse;
import com.example.spamer.user.domain.UserEntity;

/**
 * Перевод сущности в DTO. Живёт в user-service, а не в {@code user-api}: модуль контракта не
 * должен знать о сущностях и базе данных.
 */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(UserEntity u) {
        return new UserResponse(
                u.getId(),
                u.getUsername(),
                u.getEmail(),
                u.getRole(),
                u.getBalance(),
                u.getCreatedAt() == null ? null : u.getCreatedAt().toInstant(),
                u.getUpdatedAt() == null ? null : u.getUpdatedAt().toInstant());
    }
}
