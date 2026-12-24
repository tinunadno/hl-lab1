package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.application.port.in.CreateUserCommand;
import com.example.spamer.user.application.port.in.ManageUsersUseCase;
import com.example.spamer.user.application.port.in.PatchUserCommand;
import com.example.spamer.user.domain.Role;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Адаптер хранения проверяет сущность перед записью, даже если сценарий вызван не через HTTP. */
class UserEntityValidationTest extends AbstractIntegrationTest {

    @Autowired
    ManageUsersUseCase users;

    @Test
    void createRejectsInvalidEntityBeforeInsert() {
        assertThatThrownBy(() -> users.create(new CreateUserCommand(
                " ", "invalid-email", Role.USER_FREE, BigDecimal.ZERO, PASSWORD)).block())
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void patchRejectsInvalidEntityBeforeUpdate() {
        UUID id = UUID.fromString(createUser("USER_FREE", "0"));

        CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

        assertThatThrownBy(() -> users.patch(id, new PatchUserCommand(
                null, "another-invalid-email", null, null, null), supervisor).block())
                .isInstanceOf(ConstraintViolationException.class);
    }
}
