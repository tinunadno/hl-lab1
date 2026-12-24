package com.example.spamer.common.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Настройки топиков и отправки, одинаковые во всех сервисах.
 *
 * @param partitions        разделов в каждом топике
 * @param replicas          копий каждого раздела; в кластере из трёх брокеров — 3
 * @param minInsyncReplicas сколько копий должны подтвердить запись при {@code acks=all}:
 *                          при 3 копиях и значении 2 кластер переживает потерю одного брокера
 *                          без потери данных и без остановки записи
 * @param sendTimeout       сколько ждать подтверждения от брокера при синхронной отправке
 */
@ConfigurationProperties("spamer.kafka")
public record SpamerKafkaProperties(
        @DefaultValue("3") int partitions,
        @DefaultValue("3") short replicas,
        @DefaultValue("2") int minInsyncReplicas,
        @DefaultValue("10s") Duration sendTimeout) {
}
