package com.example.spamer.file.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

public record FileResponse(
        UUID id,
        UUID ownerId,
        String name,
        String contentType,
        long size,
        String sha256,
        Instant uploadedAt) {
}
