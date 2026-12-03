package com.example.spamer.user.api;

/**
 * Роли пользователей. Имена совпадают с константами {@code Roles} из модуля common: они же
 * попадают в claim {@code role} JWT-токена.
 */
public enum UserRole {
    SUPERVISOR,
    USER_FREE,
    USER_PRO,
    VICTIM,
    BUY_OPERATOR
}
