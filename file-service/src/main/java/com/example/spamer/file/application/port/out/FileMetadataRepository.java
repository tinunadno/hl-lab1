package com.example.spamer.file.application.port.out;

import com.example.spamer.file.domain.StoredFile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FileMetadataRepository {

    StoredFile save(StoredFile file);

    Optional<StoredFile> findById(UUID id);

    /** {@code ownerId == null} — все владельцы; новые первыми. */
    List<StoredFile> findPage(UUID ownerId, int page, int size);

    long count(UUID ownerId);

    void deleteById(UUID id);
}
