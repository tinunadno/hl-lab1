package com.example.spamer.user.application.port.in;

import com.example.spamer.user.domain.Role;
import java.math.BigDecimal;

public record CreateUserCommand(
        String username,
        String email,
        Role role,
        BigDecimal balance,
        String password) {

    @Override
    public String toString() {
        return "CreateUserCommand[username=" + username + ", role=" + role + ", password=***]";
    }
}
