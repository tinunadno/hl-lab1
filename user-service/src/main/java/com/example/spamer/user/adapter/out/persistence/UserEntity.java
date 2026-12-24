package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.adapter.out.persistence.validation.EnumNameLength;
import com.example.spamer.user.domain.Role;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Строка таблицы {@code users}. Ограничения совпадают с колонками миграций и проверяются
 * перед каждой записью: некорректная строка не уходит в базу.
 */
@Getter
@Setter
@Table("users")
public class UserEntity {

    @Id
    @NotNull
    private UUID id;

    @NotBlank
    @Size(max = 64)
    private String username;

    @NotBlank
    @Email
    @Size(max = 128)
    private String email;

    @NotNull
    @EnumNameLength(max = 32)
    private Role role;

    /** BCrypt-хэш. Наружу не отдаётся: в ответах API этого поля нет. */
    @NotBlank
    @Size(max = 100)
    private String passwordHash;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal balance = BigDecimal.ZERO;

    @NotNull
    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
