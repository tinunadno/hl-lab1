package com.example.spamer.common.kafka;

import com.example.spamer.events.Topics;
import java.util.Collection;
import java.util.List;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

/**
 * Все топики системы с репликацией. {@code KafkaAdmin} создаёт недостающие при старте сервиса и
 * не трогает уже существующие, поэтому один и тот же список безопасно объявлен во всех сервисах.
 */
@Configuration
@EnableConfigurationProperties(SpamerKafkaProperties.class)
public class KafkaTopicsConfig {

    @Bean
    public KafkaAdmin.NewTopics spamerTopics(SpamerKafkaProperties props) {
        return new KafkaAdmin.NewTopics(all(props).toArray(NewTopic[]::new));
    }

    static TopicBuilder topic(String name, SpamerKafkaProperties props) {
        return TopicBuilder.name(name)
                .partitions(props.partitions())
                .replicas(props.replicas())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG,
                        String.valueOf(props.minInsyncReplicas()));
    }

    /** Нужен только для тестов: собрать список без Spring-контекста. */
    static Collection<NewTopic> all(SpamerKafkaProperties props) {
        return List.of(
                // compacted: хранится последняя версия каждого сервиса, а не вся история
                topic(Topics.CATALOG_SERVICES, props)
                        .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_COMPACT)
                        .build(),
                topic(Topics.BILLING_REFUNDS, props).build(),
                topic(Topics.NOTIFICATIONS_USERS, props).build(),
                topic(Topics.NOTIFICATIONS_BILLING, props).build(),
                topic(Topics.NOTIFICATIONS_DISPATCH, props).build(),
                topic(Topics.NOTIFICATIONS_FILES, props).build());
    }
}
