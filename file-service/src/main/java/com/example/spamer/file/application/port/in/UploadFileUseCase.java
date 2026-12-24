package com.example.spamer.file.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.file.domain.StoredFile;
import java.io.InputStream;
import java.util.UUID;

public interface UploadFileUseCase {

    StoredFile upload(UploadCommand command, CurrentUser actor);

    /** {@code ownerId == null} — файл загружает сам автор запроса. */
    record UploadCommand(UUID ownerId, String name, String contentType, long size, InputStream content) {
    }
}
