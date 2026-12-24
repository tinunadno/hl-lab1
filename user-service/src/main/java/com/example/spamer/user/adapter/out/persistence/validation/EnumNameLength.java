package com.example.spamer.user.adapter.out.persistence.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumNameLengthValidator.class)
public @interface EnumNameLength {

    String message() default "enum name is too long";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    int max();
}
