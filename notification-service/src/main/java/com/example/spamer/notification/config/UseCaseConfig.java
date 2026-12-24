package com.example.spamer.notification.config;

import com.example.spamer.common.kafka.KafkaSupportConfig;
import com.example.spamer.notification.application.port.out.NotificationDelivery;
import com.example.spamer.notification.application.port.out.NotificationRepository;
import com.example.spamer.notification.application.port.out.TransactionRunner;
import com.example.spamer.notification.application.service.NotificationService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Сборка сценариев: прикладной слой не знает о Spring, всё связывается здесь. */
@Configuration
@Import(KafkaSupportConfig.class)
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public NotificationService notificationService(NotificationRepository repo, NotificationDelivery delivery,
                                                   TransactionRunner tx, Clock clock) {
        return new NotificationService(repo, delivery, tx, clock);
    }
}
