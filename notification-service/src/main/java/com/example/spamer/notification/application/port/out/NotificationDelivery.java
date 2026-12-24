package com.example.spamer.notification.application.port.out;

import com.example.spamer.notification.domain.Notification;

/** Канал доставки пользователю (e-mail, push). В учебной версии — запись в лог. */
public interface NotificationDelivery {

    void deliver(Notification notification);
}
