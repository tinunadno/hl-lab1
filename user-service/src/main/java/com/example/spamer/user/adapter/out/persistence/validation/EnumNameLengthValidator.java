package com.example.spamer.user.adapter.out.persistence.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EnumNameLengthValidator implements ConstraintValidator<EnumNameLength, Enum<?>> {

    private int max;

    @Override
    public void initialize(EnumNameLength constraint) {
        max = constraint.max();
    }

    @Override
    public boolean isValid(Enum<?> value, ConstraintValidatorContext context) {
        return value == null || value.name().length() <= max;
    }
}
