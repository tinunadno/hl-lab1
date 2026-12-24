package com.example.spamer.user.application.port.in;

import com.example.spamer.user.domain.Role;
import java.math.BigDecimal;

/** {@code null} в поле означает «не менять». */
public record PatchUserCommand(
        String username,
        String email,
        Role role,
        BigDecimal balance,
        String password) {

    /** Есть ли изменения, которые разрешены только супервайзеру. */
    public boolean touchesPrivilegedFields() {
        return username != null || role != null || balance != null;
    }

    @Override
    public String toString() {
        return "PatchUserCommand[username=" + username + ", email=" + email + ", role=" + role
                + ", balance=" + balance + ", password=" + (password == null ? null : "***") + "]";
    }
}
