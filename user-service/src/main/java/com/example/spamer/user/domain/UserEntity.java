package com.example.spamer.user.domain;

import com.example.spamer.user.api.UserRole;
import com.example.spamer.user.validation.EnumNameLength;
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
    private UserRole role;

    /** BCrypt-хэш. Наружу не отдаётся: {@code UserResponse} это поле не содержит. */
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
