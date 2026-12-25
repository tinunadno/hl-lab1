package com.example.spamer.common.kafka;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;

public class EventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final EventCodec codec;
    private final Duration timeout;

    public EventPublisher(KafkaTemplate<String, String> kafka, EventCodec codec, Duration timeout) {
        this.kafka = kafka;
        this.codec = codec;
        this.timeout = timeout;
    }

    public void publish(String topic, String key, Object event) {
        publishRaw(topic, key, codec.write(event));
    }

    /** Отправить уже готовый JSON (outbox хранит событие сериализованным). */
    public void publishRaw(String topic, String key, String payload) {
        try {
            kafka.send(topic, key, payload).get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PublishFailedException(topic, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new PublishFailedException(topic, e);
        }
    }

    public CompletableFuture<Void> publishAsync(String topic, String key, Object event) {
        return kafka.send(topic, key, codec.write(event)).thenApply(result -> null);
    }

    /** Брокер не подтвердил запись. */
    public static class PublishFailedException extends RuntimeException {

        public PublishFailedException(String topic, Throwable cause) {
            super("Kafka did not acknowledge a message to " + topic + ": " + cause.getMessage(), cause);
        }
    }
}
