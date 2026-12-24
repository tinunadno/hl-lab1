package com.example.spamer.notification.adapter.out.delivery;

import com.example.spamer.notification.application.port.out.NotificationDelivery;
import com.example.spamer.notification.domain.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Учебный канал доставки: пишет уведомление в лог. Настоящий e-mail или push подключается
 * новой реализацией порта, без изменений в сценариях.
 */
@Component
public class LogNotificationDelivery implements NotificationDelivery {

    private static final Logger log = LoggerFactory.getLogger(LogNotificationDelivery.class);

    @Override
    public void deliver(Notification n) {
        log.info("[notify] user={} type={} from={}: {} — {}",
                n.userId(), n.type(), n.source(), n.title(), n.message());
    }
}
