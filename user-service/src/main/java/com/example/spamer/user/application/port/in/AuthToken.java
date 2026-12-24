package com.example.spamer.user.application.port.in;

import com.example.spamer.user.domain.Role;
import java.time.Instant;
import java.util.UUID;

public record AuthToken(String value, Instant expiresAt, UUID userId, Role role) {
}
