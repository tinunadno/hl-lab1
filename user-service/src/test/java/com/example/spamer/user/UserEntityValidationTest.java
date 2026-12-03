package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.user.domain.UserRole;
import com.example.spamer.user.dto.CreateUserRequest;
import com.example.spamer.user.dto.PatchUserRequest;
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
                " ", "invalid-email", UserRole.USER_FREE, BigDecimal.ZERO)).block())
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void patchRejectsInvalidEntityBeforeUpdate() {
        UUID id = UUID.fromString(createUser("USER_FREE", "0"));

        assertThatThrownBy(() -> users.patch(id, new PatchUserRequest(
                null, "another-invalid-email", null, null)).block())
                .isInstanceOf(ConstraintViolationException.class);
    }
}
