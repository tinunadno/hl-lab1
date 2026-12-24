package com.example.spamer.file.config;

import com.example.spamer.common.kafka.KafkaSupportConfig;
import com.example.spamer.file.application.port.out.BinaryStorage;
import com.example.spamer.file.application.port.out.FileMetadataRepository;
import com.example.spamer.file.application.port.out.NotificationSender;
import com.example.spamer.file.application.port.out.TransactionRunner;
import com.example.spamer.file.application.service.FileService;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.util.unit.DataSize;

/** Сборка сценариев: application-слой не знает о Spring, зависимости передаются здесь. */
@Configuration
@Import(KafkaSupportConfig.class)
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public FileService fileService(FileMetadataRepository files, BinaryStorage storage,
                                   NotificationSender notifications, TransactionRunner tx, Clock clock,
                                   @Value("${spamer.files.max-size:10MB}") DataSize maxSize) {
        return new FileService(files, storage, notifications, tx, clock, maxSize.toBytes());
    }
}
