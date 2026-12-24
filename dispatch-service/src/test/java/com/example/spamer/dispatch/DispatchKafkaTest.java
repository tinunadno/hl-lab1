package com.example.spamer.dispatch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.adapter.out.client.UserClient;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase.SendCommand;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.RefundCommand;
import com.example.spamer.events.Topics;
import com.example.spamer.user.api.BalanceResponse;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Настоящие Kafka-адаптеры: реплика каталога, команды возврата, уведомления. */
@SpringBootTest
@Testcontainers
@EmbeddedKafka(partitions = 1)
class DispatchKafkaTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static volatile int receiverStatus = 200;
    static final HttpServer STUB;

    static {
        try {
            STUB = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            STUB.createContext("/inbox", exchange -> {
                byte[] reply = "{}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(receiverStatus, reply.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(reply);
                }
            });
            STUB.start();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void senderTarget(DynamicPropertyRegistry registry) {
        registry.add("spamer.sender.target-url",
                () -> "http://127.0.0.1:" + STUB.getAddress().getPort() + "/inbox");
    }

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired EventCodec codec;
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired CatalogReplica replica;
    @Autowired SendSpamUseCase spam;

    @MockitoBean UserClient users;

    final CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

    private UUID serviceFromKafka(String price) {
        UUID id = UUID.randomUUID();
        kafka.send(Topics.CATALOG_SERVICES, id.toString(),
                codec.write(CatalogServiceEvent.changed(id, "svc-" + id, new BigDecimal(price), true)));
        await().atMost(Duration.ofSeconds(20)).until(() -> replica.find(id).isPresent());
        return id;
    }

    @Test
    void catalogEventsMaintainPriceReplica() {
        UUID id = serviceFromKafka("1.5000");
        assertThat(replica.find(id)).get()
                .satisfies(o -> assertThat(o.pricePerMessage()).isEqualByComparingTo("1.5"));

        kafka.send(Topics.CATALOG_SERVICES, id.toString(),
                codec.write(CatalogServiceEvent.changed(id, "renamed", new BigDecimal("3"), false)));
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertThat(replica.find(id)).get()
                .satisfies(o -> assertThat(o.active()).isFalse()));

        kafka.send(Topics.CATALOG_SERVICES, id.toString(), codec.write(CatalogServiceEvent.removed(id)));
        await().atMost(Duration.ofSeconds(20)).until(() -> replica.find(id).isEmpty());
    }

    @Test
    void failedDeliveryPublishesRefundCommand() {
        UUID serviceId = serviceFromKafka("2.0000");
        UUID userId = UUID.randomUUID();
        when(users.debit(eq(userId), any())).thenReturn(new BalanceResponse(new BigDecimal("8.00")));
        receiverStatus = 503;
        try {
            try {
                spam.send(new SendCommand(userId, serviceId, "x@example.com", "hi", 1), supervisor);
            } catch (RuntimeException expected) {
                // рассылка сорвалась — это и проверяем
            }
        } finally {
            receiverStatus = 200;
        }

        List<String> refunds = read(Topics.BILLING_REFUNDS, userId.toString(), 1);
        assertThat(refunds).singleElement().satisfies(json -> {
            RefundCommand command = codec.read(json, RefundCommand.class);
            assertThat(command.userId()).isEqualTo(userId);
            assertThat(command.reason()).contains("HTTP 503");
        });
        assertThat(read(Topics.NOTIFICATIONS_DISPATCH, userId.toString(), 1))
                .anySatisfy(json -> assertThat(codec.read(json, NotificationEvent.class).type())
                        .isEqualTo(NotificationTypes.SPAM_FAILED));
    }

    @Test
    void successfulSendNotifiesUser() {
        UUID serviceId = serviceFromKafka("1.0000");
        UUID userId = UUID.randomUUID();
        when(users.debit(eq(userId), any())).thenReturn(new BalanceResponse(new BigDecimal("9.00")));

        spam.send(new SendCommand(userId, serviceId, "x@example.com", "hi", 1), supervisor);

        assertThat(read(Topics.NOTIFICATIONS_DISPATCH, userId.toString(), 1))
                .anySatisfy(json -> {
                    NotificationEvent n = codec.read(json, NotificationEvent.class);
                    assertThat(n.type()).isEqualTo(NotificationTypes.SPAM_SENT);
                    assertThat(n.source()).isEqualTo("dispatch-service");
                });
    }

    private List<String> read(String topic, String key, int expected) {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "dispatch-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<String> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(topic));
            long deadline = System.currentTimeMillis() + 20_000;
            while (found.size() < expected && System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) {
                        found.add(record.value());
                    }
                }
            }
        }
        return found;
    }
}
