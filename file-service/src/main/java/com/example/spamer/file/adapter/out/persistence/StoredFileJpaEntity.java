package com.example.spamer.file.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "files")
public class StoredFileJpaEntity {

    @Id
    private UUID id;

    @NotNull
    @Column(nullable = false)
    private UUID ownerId;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String originalName;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String contentType;

    @Positive
    @Column(name = "size_bytes", nullable = false)
    private long size;

    @NotBlank
    @Size(min = 64, max = 64)
    @Column(nullable = false, length = 64)
    private String checksum;

    @NotBlank
    @Size(max = 512)
    @Column(nullable = false, length = 512, unique = true)
    private String objectKey;

    @NotNull
    @Column(nullable = false)
    private Instant uploadedAt;
}
