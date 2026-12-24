package com.example.spamer.common.kafka;

import com.example.spamer.common.kafka.EventCodec.MalformedEventException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Подключается сервисами, которые работают с Kafka: топики, кодек, отправитель и обработчик
 * ошибок консьюмеров.
 */
@Configuration
@Import(KafkaTopicsConfig.class)
public class KafkaSupportConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaSupportConfig.class);

    @Bean
    public EventCodec eventCodec(ObjectMapper json) {
        return new EventCodec(json);
    }

    @Bean
    public EventPublisher eventPublisher(
            KafkaTemplate<String, String> kafka, EventCodec codec, SpamerKafkaProperties props) {
        return new EventPublisher(kafka, codec, props.sendTimeout());
    }

    /**
     * Сбой обработки сообщения повторяется 3 раза с паузой в секунду, затем сообщение
     * пропускается с записью в лог, чтобы одно «ядовитое» сообщение не остановило раздел.
     * Неразбираемый JSON не повторяется вовсе.
     */
    @Bean
    public CommonErrorHandler kafkaErrorHandler() {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                (record, ex) -> log.error("Skipping message {}-{}@{} after retries: {}",
                        record.topic(), record.partition(), record.offset(), ex.getMessage()),
                new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(MalformedEventException.class);
        return handler;
    }
}
