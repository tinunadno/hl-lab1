package com.example.spamer.catalog.config;

import com.example.spamer.catalog.application.port.in.ManageCatalogUseCase;
import com.example.spamer.catalog.application.port.out.CatalogEntryRepository;
import com.example.spamer.catalog.application.port.out.CatalogEventPublisher;
import com.example.spamer.catalog.application.port.out.TransactionRunner;
import com.example.spamer.catalog.application.service.CatalogManagementService;
import com.example.spamer.common.kafka.KafkaSupportConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Сборка приложения: сценарии получают реализации портов из адаптеров. Только здесь
 * application-слой встречается со Spring.
 */
@Configuration
@EnableScheduling
@Import(KafkaSupportConfig.class)
public class UseCaseConfig {

    @Bean
    public ManageCatalogUseCase manageCatalogUseCase(
            CatalogEntryRepository repo, CatalogEventPublisher events, TransactionRunner tx) {
        return new CatalogManagementService(repo, events, tx);
    }
}
