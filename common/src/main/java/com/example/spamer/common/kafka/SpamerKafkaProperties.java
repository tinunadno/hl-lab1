package com.example.spamer.common.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;


@ConfigurationProperties("spamer.kafka")
public record SpamerKafkaProperties(
        @DefaultValue("3") int partitions,
        @DefaultValue("3") short replicas,
        @DefaultValue("2") int minInsyncReplicas,
        @DefaultValue("10s") Duration sendTimeout) {
}
