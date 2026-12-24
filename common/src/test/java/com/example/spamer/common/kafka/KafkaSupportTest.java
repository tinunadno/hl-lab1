package com.example.spamer.common.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.spamer.common.kafka.EventCodec.MalformedEventException;
import com.example.spamer.common.kafka.EventPublisher.PublishFailedException;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.RefundCommand;
import com.example.spamer.events.Topics;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.SendResult;

class KafkaSupportTest {

    final SpamerKafkaProperties props = new SpamerKafkaProperties(3, (short) 3, 2, Duration.ofSeconds(1));
    final EventCodec codec = new EventCodec(new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void everyTopicIsReplicatedAndCatalogIsCompacted() {
        Map<String, NewTopic> topics = KafkaTopicsConfig.all(props).stream()
                .collect(Collectors.toMap(NewTopic::name, t -> t));

        assertThat(topics).containsOnlyKeys(
                Topics.CATALOG_SERVICES, Topics.BILLING_REFUNDS, Topics.NOTIFICATIONS_USERS,
                Topics.NOTIFICATIONS_BILLING, Topics.NOTIFICATIONS_DISPATCH, Topics.NOTIFICATIONS_FILES);
        topics.values().forEach(topic -> {
            assertThat(topic.numPartitions()).isEqualTo(3);
            assertThat(topic.replicationFactor()).isEqualTo((short) 3);
            assertThat(topic.configs()).containsEntry("min.insync.replicas", "2");
        });
        assertThat(topics.get(Topics.CATALOG_SERVICES).configs())
                .containsEntry("cleanup.policy", "compact");
        assertThat(topics.get(Topics.BILLING_REFUNDS).configs()).doesNotContainKey("cleanup.policy");
    }

    @Test
    void notificationPatternMatchesAllNotificationTopics() {
        assertThat(Topics.NOTIFICATIONS_FILES).matches(Topics.NOTIFICATIONS_PATTERN);
        assertThat(Topics.NOTIFICATIONS_USERS).matches(Topics.NOTIFICATIONS_PATTERN);
        assertThat(Topics.BILLING_REFUNDS).doesNotMatch(Topics.NOTIFICATIONS_PATTERN);
    }

    @Test
    void eventsRoundTripThroughJson() {
        UUID id = UUID.randomUUID();
        CatalogServiceEvent changed = CatalogServiceEvent.changed(id, "bulk", new BigDecimal("1.5000"), true);
        RefundCommand refund = new RefundCommand(UUID.randomUUID(), id, UUID.randomUUID(), "failed", Instant.now());
        NotificationEvent note = NotificationEvent.of(id, "SPAM_SENT", "Sent", "3 messages", "dispatch-service");

        assertThat(codec.read(codec.write(changed), CatalogServiceEvent.class)).isEqualTo(changed);
        assertThat(codec.read(codec.write(refund), RefundCommand.class)).isEqualTo(refund);
        assertThat(codec.read(codec.write(note), NotificationEvent.class)).isEqualTo(note);
        assertThat(CatalogServiceEvent.removed(id).deleted()).isTrue();
    }

    @Test
    void malformedJsonIsReportedAsNonRetryable() {
        assertThatThrownBy(() -> codec.read("{not json", RefundCommand.class))
                .isInstanceOf(MalformedEventException.class)
                .hasMessageContaining("RefundCommand");
        assertThatThrownBy(() -> codec.write(new Object()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishWaitsForBrokerAcknowledgement() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture((SendResult<String, String>) null));
        EventPublisher publisher = new EventPublisher(kafka, codec, Duration.ofSeconds(1));
        NotificationEvent note = NotificationEvent.of(UUID.randomUUID(), "T", "t", "m", "s");

        publisher.publish(Topics.NOTIFICATIONS_USERS, "k", note);
        publisher.publishRaw(Topics.BILLING_REFUNDS, "k2", "{}");

        verify(kafka).send(Topics.NOTIFICATIONS_USERS, "k", codec.write(note));
        verify(kafka).send(Topics.BILLING_REFUNDS, "k2", "{}");
        assertThat(publisher.publishAsync(Topics.NOTIFICATIONS_USERS, "k", note)).isCompleted();
    }

    @Test
    @SuppressWarnings("unchecked")
    void failedOrSlowAcknowledgementIsAnError() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")))
                .thenReturn(new CompletableFuture<>());
        EventPublisher publisher = new EventPublisher(kafka, codec, Duration.ofMillis(50));

        assertThatThrownBy(() -> publisher.publishRaw(Topics.BILLING_REFUNDS, "k", "{}"))
                .isInstanceOf(PublishFailedException.class)
                .hasMessageContaining("broker down");
        assertThatThrownBy(() -> publisher.publishRaw(Topics.BILLING_REFUNDS, "k", "{}"))
                .isInstanceOf(PublishFailedException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void supportConfigBuildsBeans() {
        KafkaSupportConfig config = new KafkaSupportConfig();
        EventCodec built = config.eventCodec(new ObjectMapper());

        assertThat(config.eventPublisher(mock(KafkaTemplate.class), built, props)).isNotNull();
        assertThat(config.kafkaErrorHandler()).isInstanceOf(DefaultErrorHandler.class);
    }
}
