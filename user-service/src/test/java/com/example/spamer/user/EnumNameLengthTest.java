package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.spamer.user.adapter.out.persistence.UserEntity;
import com.example.spamer.user.adapter.out.persistence.validation.EnumNameLength;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class EnumNameLengthTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsEnumNameLongerThanColumn() {
        assertThat(validator.validate(new RoleHolder(TestRole.A_ROLE_NAME_LONGER_THAN_THIRTY_TWO_CHARACTERS)))
                .isNotEmpty();
    }

    @Test
    void acceptsEnumNameWithinColumnAndNull() {
        assertThat(validator.validate(new RoleHolder(TestRole.SHORT))).isEmpty();
        assertThat(validator.validate(new RoleHolder(null))).isEmpty();
    }

    @Test
    void userRoleUsesMigrationColumnLimit() {
        assertThat(validator.getConstraintsForClass(UserEntity.class)
                .getConstraintsForProperty("role")
                .getConstraintDescriptors())
                .anySatisfy(descriptor -> {
                    assertThat(descriptor.getAnnotation()).isInstanceOf(EnumNameLength.class);
                    assertThat(descriptor.getAttributes()).containsEntry("max", 32);
                });
    }

    private record RoleHolder(@EnumNameLength(max = 32) TestRole role) {
    }

    private enum TestRole {
        SHORT,
        A_ROLE_NAME_LONGER_THAN_THIRTY_TWO_CHARACTERS
    }
}
