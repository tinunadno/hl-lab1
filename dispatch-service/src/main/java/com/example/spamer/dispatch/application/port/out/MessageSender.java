package com.example.spamer.dispatch.application.port.out;

import com.example.spamer.dispatch.domain.Delivery;

/** Доставка сообщения на приёмник, адрес которого задаёт оператор в конфигурации. */
public interface MessageSender {

    Delivery send(String contact, String body, int index);

    String target();
}
