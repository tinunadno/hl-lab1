package com.example.spamer.file.application.port.out;

import java.util.UUID;

public interface NotificationSender {

    void send(Notification notification);

    enum Kind { FILE_UPLOADED, FILE_DELETED }

    record Notification(UUID userId, Kind kind, String title, String message) {
    }
}
