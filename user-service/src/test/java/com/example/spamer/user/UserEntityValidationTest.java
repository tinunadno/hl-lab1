package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.api.CreateUserRequest;
import com.example.spamer.user.api.PatchUserRequest;
import com.example.spamer.user.api.UserRole;
import com.example.spamer.user.service.UserService;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserEntityValidationTest extends AbstractIntegrationTest {

    @Autowired
    UserService users;

    @Test
    void createRejectsInvalidEntityBeforeInsert() {
        assertThatThrownBy(() -> users.create(new CreateUserRequest(
                " ", "invalid-email", UserRole.USER_FREE, BigDecimal.ZERO, PASSWORD)).block())
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void patchRejectsInvalidEntityBeforeUpdate() {
        UUID id = UUID.fromString(createUser("USER_FREE", "0"));

        CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

        assertThatThrownBy(() -> users.patch(id, new PatchUserRequest(
                null, "another-invalid-email", null, null, null), supervisor).block())
                .isInstanceOf(ConstraintViolationException.class);
    }
}
