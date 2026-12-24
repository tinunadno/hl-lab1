package com.example.spamer.dispatch.application.port.out;

import java.util.UUID;

/** Уведомить пользователя «по возможности»: сбой отправки не влияет на рассылку. */
public interface NotificationSender {

    void send(Notification notification);

    enum Kind {
        SPAM_SENT,
        SPAM_FAILED
    }

    record Notification(UUID userId, Kind kind, String title, String message) {
    }
}
