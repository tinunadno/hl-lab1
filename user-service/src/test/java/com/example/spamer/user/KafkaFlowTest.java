package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.RefundCommand;
import com.example.spamer.events.Topics;
import com.example.spamer.user.application.port.out.CatalogReplica;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;

/** Сквозные проверки Kafka: события каталога, команды возврата и уведомления. */
class KafkaFlowTest extends AbstractIntegrationTest {

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    EventCodec codec;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    CatalogReplica replica;

    @Test
    void catalogEventsKeepLocalCopyInSync() {
        UUID id = UUID.randomUUID();

        kafka.send(Topics.CATALOG_SERVICES, id.toString(),
                codec.write(CatalogServiceEvent.changed(id, "from-kafka", BigDecimal.ONE, true)));
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(replica.find(id).block()).isNotNull()
                        .satisfies(s -> assertThat(s.name()).isEqualTo("from-kafka")));

        kafka.send(Topics.CATALOG_SERVICES, id.toString(), codec.write(CatalogServiceEvent.removed(id)));
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(replica.find(id).block()).isNull());
    }

    @Test
    void subscriptionWorksForServiceLearnedFromKafka() {
        UUID serviceId = UUID.randomUUID();
        kafka.send(Topics.CATALOG_SERVICES, serviceId.toString(),
                codec.write(CatalogServiceEvent.changed(serviceId, "kafka-svc-" + serviceId, BigDecimal.TEN, true)));
        String userId = createUser("USER_FREE", "0");

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                post("/api/v1/subscriptions", Map.of("userId", userId, "serviceId", serviceId))
                        .expectStatus().isCreated());
    }

    @Test
    void refundCommandFromKafkaReturnsMoneyOnceAndNotifies() {
        String userId = createUser("USER_PRO", "10.00");
        UUID operation = UUID.randomUUID();
        internal("/internal/v1/users/" + userId + "/balance/debit",
                Map.of("operationId", operation, "amount", "4.00"))
                .expectStatus().isOk()
                .expectBody().jsonPath("$.balance").isEqualTo(6.0);

        RefundCommand command = new RefundCommand(operation, UUID.fromString(userId),
                UUID.randomUUID(), "receiver rejected", Instant.now());
        // команда доставлена дважды: деньги должны вернуться один раз
        kafka.send(Topics.BILLING_REFUNDS, userId, codec.write(command));
        kafka.send(Topics.BILLING_REFUNDS, userId, codec.write(command));

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                web.get().uri("/api/v1/users/{id}", userId).exchange()
                        .expectBody().jsonPath("$.balance").isEqualTo(10.0));

        List<NotificationEvent> notes = readNotifications(Topics.NOTIFICATIONS_BILLING, userId, 1);
        assertThat(notes).singleElement().satisfies(n -> {
            assertThat(n.type()).isEqualTo(NotificationTypes.BALANCE_REFUNDED);
            assertThat(n.source()).isEqualTo("user-service");
        });
    }

    @Test
    void refundForDeletedUserIsDroppedWithoutBlockingTheTopic() {
        RefundCommand ghost = new RefundCommand(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "user gone", Instant.now());
        kafka.send(Topics.BILLING_REFUNDS, ghost.userId().toString(), codec.write(ghost));
        kafka.send(Topics.BILLING_REFUNDS, "broken", "{not json");

        String userId = createUser("USER_PRO", "5.00");
        UUID operation = UUID.randomUUID();
        internal("/internal/v1/users/" + userId + "/balance/debit",
                Map.of("operationId", operation, "amount", "5.00"))
                .expectStatus().isOk();
        kafka.send(Topics.BILLING_REFUNDS, userId, codec.write(new RefundCommand(
                operation, UUID.fromString(userId), UUID.randomUUID(), "after ghost", Instant.now())));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                web.get().uri("/api/v1/users/{id}", userId).exchange()
                        .expectBody().jsonPath("$.balance").isEqualTo(5.0));
    }

    @Test
    void newUserGetsWelcomeNotification() {
        String userId = createUser("USER_FREE", "0");

        assertThat(readNotifications(Topics.NOTIFICATIONS_USERS, userId, 1))
                .anySatisfy(n -> assertThat(n.type()).isEqualTo(NotificationTypes.USER_CREATED));
    }

    private List<NotificationEvent> readNotifications(String topic, String userId, int expected) {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "user-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<NotificationEvent> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(topic));
            long deadline = System.currentTimeMillis() + 20_000;
            while (found.size() < expected && System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (userId.equals(record.key())) {
                        found.add(codec.read(record.value(), NotificationEvent.class));
                    }
                }
            }
            // убедиться, что дубликатов нет: дочитать то, что уже пришло
            for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofSeconds(2))) {
                if (userId.equals(record.key())) {
                    found.add(codec.read(record.value(), NotificationEvent.class));
                }
            }
        }
        return found;
    }
}
