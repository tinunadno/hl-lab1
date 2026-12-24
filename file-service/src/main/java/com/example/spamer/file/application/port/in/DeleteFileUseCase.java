package com.example.spamer.file.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import java.util.UUID;

public interface DeleteFileUseCase {

    void delete(UUID id, CurrentUser actor);
}
