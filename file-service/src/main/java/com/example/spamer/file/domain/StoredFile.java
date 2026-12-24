package com.example.spamer.file.domain;

import com.example.spamer.common.error.BusinessException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Метаданные загруженного файла. Содержимое лежит в объектном хранилище под {@code objectKey}. */
public final class StoredFile {

    public static final int MAX_NAME_LENGTH = 255;
    public static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final UUID id;
    private final UUID ownerId;
    private final String originalName;
    private final String contentType;
    private final long size;
    private final String checksum;
    private final String objectKey;
    private final Instant uploadedAt;

    private StoredFile(UUID id, UUID ownerId, String originalName, String contentType, long size,
                       String checksum, String objectKey, Instant uploadedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.checksum = checksum;
        this.objectKey = objectKey;
        this.uploadedAt = uploadedAt;
    }

    /** Ключ объекта: файлы владельца лежат под общим префиксом. */
    public static String objectKey(UUID ownerId, UUID fileId) {
        return ownerId + "/" + fileId;
    }

    /** Проверка входных данных до записи байтов в хранилище. */
    public static void validate(String name, long size, long maxSize) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("File name must not be blank");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("File name is longer than " + MAX_NAME_LENGTH + " characters");
        }
        if (size <= 0) {
            throw new BusinessException("File is empty");
        }
        if (size > maxSize) {
            throw new BusinessException("File is larger than " + maxSize + " bytes");
        }
    }

    public static StoredFile upload(UUID id, UUID ownerId, String name, String contentType, long size,
                                    long maxSize, String checksum, Instant uploadedAt) {
        validate(name, size, maxSize);
        String type = contentType == null || contentType.isBlank() ? DEFAULT_CONTENT_TYPE : contentType;
        return new StoredFile(id, ownerId, name.strip(), type, size, checksum,
                objectKey(ownerId, id), uploadedAt);
    }

    public static StoredFile restore(UUID id, UUID ownerId, String originalName, String contentType,
                                     long size, String checksum, String objectKey, Instant uploadedAt) {
        return new StoredFile(id, ownerId, originalName, contentType, size, checksum, objectKey, uploadedAt);
    }

    public UUID id() {
        return id;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String originalName() {
        return originalName;
    }

    public String contentType() {
        return contentType;
    }

    public long size() {
        return size;
    }

    public String checksum() {
        return checksum;
    }

    public String objectKey() {
        return objectKey;
    }

    public Instant uploadedAt() {
        return uploadedAt;
    }
}
