package com.example.spamer.file.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.file.domain.StoredFile;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

/** Владелец видит свои файлы, супервайзер — все. */
public interface QueryFilesUseCase {

    StoredFile get(UUID id, CurrentUser actor);

    List<StoredFile> list(UUID ownerFilter, int page, int size, CurrentUser actor);

    long count(UUID ownerFilter, CurrentUser actor);

    FileContent download(UUID id, CurrentUser actor);

    /** Поток нужно закрыть после чтения. */
    record FileContent(StoredFile meta, InputStream stream) {
    }
}
