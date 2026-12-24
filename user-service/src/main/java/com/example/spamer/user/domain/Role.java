package com.example.spamer.user.domain;

/** Роли пользователей. Имена совпадают с ролями в JWT и с {@code UserRole} в user-api. */
public enum Role {
    SUPERVISOR,
    USER_FREE,
    USER_PRO,
    VICTIM,
    BUY_OPERATOR
}
