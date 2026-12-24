package com.example.spamer.notification;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.common.security.JwtIssuerConfig;
import com.example.spamer.common.security.JwtTokenIssuer;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.Topics;
import com.example.spamer.notification.adapter.out.persistence.NotificationJpaRepository;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Сообщения из всех топиков notifications.* приходят в один сервис и отдаются по REST. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@EmbeddedKafka(partitions = 1, topics = {
        Topics.NOTIFICATIONS_USERS, Topics.NOTIFICATIONS_BILLING,
        Topics.NOTIFICATIONS_DISPATCH, Topics.NOTIFICATIONS_FILES})
@Import(JwtIssuerConfig.class)
class NotificationApiTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired EventCodec codec;
    @Autowired JwtTokenIssuer tokens;
    @Autowired NotificationJpaRepository rows;

    final UUID alice = UUID.randomUUID();
    final UUID bob = UUID.randomUUID();

    @BeforeEach
    void clean() {
        rows.deleteAll();
    }

    private String bearer(UUID id, String role) {
        return "Bearer " + tokens.issueForUser(id, "u-" + id, role).value();
    }

    private NotificationEvent publish(String topic, UUID user, String type, String source) {
        NotificationEvent event = new NotificationEvent(UUID.randomUUID(), user, type, "title " + type,
                "message", source, java.time.Instant.now());
        kafka.send(topic, user.toString(), codec.write(event));
        return event;
    }

    @Test
    void eventsFromEveryNotificationTopicAreServed() throws Exception {
        publish(Topics.NOTIFICATIONS_USERS, alice, NotificationTypes.USER_CREATED, "user-service");
        publish(Topics.NOTIFICATIONS_BILLING, alice, NotificationTypes.BALANCE_REFUNDED, "user-service");
        publish(Topics.NOTIFICATIONS_DISPATCH, alice, NotificationTypes.SPAM_SENT, "dispatch-service");
        NotificationEvent file = publish(Topics.NOTIFICATIONS_FILES, bob, NotificationTypes.FILE_UPLOADED, "file-service");
        // повторная доставка того же события не дублирует уведомление
        kafka.send(Topics.NOTIFICATIONS_FILES, bob.toString(), codec.write(file));

        await().atMost(Duration.ofSeconds(30)).until(() -> rows.count() == 4);

        mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(alice, "USER_FREE")))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "3"))
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(get("/api/v1/notifications").param("userId", bob.toString())
                        .header("Authorization", bearer(alice, "USER_FREE")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(UUID.randomUUID(), "SUPERVISOR")))
                .andExpect(header().string("X-Total-Count", "4"));

        mvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", bearer(bob, "USER_FREE")))
                .andExpect(jsonPath("$.unread").value(1));

        mvc.perform(post("/api/v1/notifications/{id}/read", file.eventId())
                        .header("Authorization", bearer(alice, "USER_FREE")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/notifications/{id}/read", file.eventId())
                        .header("Authorization", bearer(bob, "USER_FREE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.source").value("file-service"));

        mvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", bearer(bob, "USER_FREE")))
                .andExpect(jsonPath("$.unread").value(0));
    }

    @Test
    void malformedMessageIsSkippedAndListenerKeepsWorking() {
        kafka.send(Topics.NOTIFICATIONS_DISPATCH, alice.toString(), "{not json");
        publish(Topics.NOTIFICATIONS_DISPATCH, alice, NotificationTypes.SPAM_FAILED, "dispatch-service");

        await().atMost(Duration.ofSeconds(30)).until(() -> rows.count() == 1);
    }

    @Test
    void anonymousRequestRejected() throws Exception {
        mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    }
}
