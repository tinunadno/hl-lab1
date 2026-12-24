package com.example.spamer.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.spamer.catalog.adapter.in.web.dto.ServiceResponse;
import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.common.security.JwtProperties;
import com.example.spamer.common.security.JwtSupport;
import com.example.spamer.common.security.JwtTokenIssuer;
import com.example.spamer.events.CatalogServiceEvent;
import com.example.spamer.events.Topics;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureWebTestClient
@Testcontainers
@EmbeddedKafka(partitions = 1)
class ServiceCatalogApiTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    WebTestClient anonymous;

    @Autowired
    JwtProperties jwt;

    @Autowired
    EmbeddedKafkaBroker kafka;

    @Autowired
    EventCodec codec;

    /** Клиент с токеном супервайзера. */
    WebTestClient web;

    @BeforeEach
    void authenticate() {
        web = as("SUPERVISOR");
    }

    private WebTestClient as(String role) {
        String token = new JwtTokenIssuer(JwtSupport.encoder(jwt), jwt)
                .issueForUser(UUID.randomUUID(), "test-" + role, role).value();
        return anonymous.mutate()
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
    }

    private ServiceResponse create(String name) {
        return web.post().uri("/api/v1/services")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "description", "desc", "pricePerMessage", "2.5000"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ServiceResponse.class)
                .returnResult().getResponseBody();
    }

    @Test
    void crudLifecycle() {
        ServiceResponse created = create("catalog-" + System.nanoTime());
        assertThat(created.active()).isTrue();

        web.get().uri("/api/v1/services/{id}", created.id()).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.pricePerMessage").isEqualTo(2.5);

        web.put().uri("/api/v1/services/{id}", created.id())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "name", "replaced-" + System.nanoTime(),
                        "pricePerMessage", "3.0000",
                        "active", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.active").isEqualTo(false);

        web.patch().uri("/api/v1/services/{id}", created.id())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("active", true, "description", "patched"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.active").isEqualTo(true)
                .jsonPath("$.description").isEqualTo("patched");

        web.get().uri("/api/v1/services?page=0&size=20").exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Total-Count");

        web.delete().uri("/api/v1/services/{id}", created.id()).exchange()
                .expectStatus().isNoContent();
        web.get().uri("/api/v1/services/{id}", created.id()).exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.status").isEqualTo(404);
    }

    @Test
    void createSetsLocationHeader() {
        web.post().uri("/api/v1/services")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "location-" + System.nanoTime(), "pricePerMessage", "2.5000"))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueMatches("Location", "/api/v1/services/[0-9a-f-]{36}");
    }

    @Test
    void duplicateNameConflicts() {
        String name = "dup-" + System.nanoTime();
        create(name);

        web.post().uri("/api/v1/services")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "pricePerMessage", "1.0000"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void validationErrorHasDetails() {
        web.post().uri("/api/v1/services")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "", "pricePerMessage", "-1"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.details").isNotEmpty();
    }

    @Test
    void sizeAboveLimitRejected() {
        web.get().uri("/api/v1/services?size=51").exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void malformedIdRejected() {
        web.get().uri("/api/v1/services/not-a-uuid").exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void buyOperatorEditsCatalog() {
        as("BUY_OPERATOR").post().uri("/api/v1/services")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "op-" + System.nanoTime(), "pricePerMessage", "1.0000"))
                .exchange()
                .expectStatus().isCreated();
    }

    @Test
    void clientsReadButCannotEditCatalog() {
        ServiceResponse created = create("ro-" + System.nanoTime());

        for (String role : new String[] {"USER_PRO", "USER_FREE", "VICTIM", "SERVICE"}) {
            WebTestClient client = as(role);
            client.get().uri("/api/v1/services/{id}", created.id()).exchange()
                    .expectStatus().isOk();
            client.post().uri("/api/v1/services")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("name", "nope-" + System.nanoTime(), "pricePerMessage", "1.0000"))
                    .exchange()
                    .expectStatus().isForbidden()
                    .expectBody().jsonPath("$.status").isEqualTo(403);
            client.delete().uri("/api/v1/services/{id}", created.id()).exchange()
                    .expectStatus().isForbidden();
        }
    }

    @Test
    void anonymousIsRejected() {
        anonymous.get().uri("/api/v1/services").exchange()
                .expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.status").isEqualTo(401);
    }

    @Test
    void everyChangeReachesKafkaThroughOutbox() {
        ServiceResponse created = create("kafka-" + System.nanoTime());
        web.patch().uri("/api/v1/services/{id}", created.id())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerMessage", "4.0000"))
                .exchange()
                .expectStatus().isOk();
        web.delete().uri("/api/v1/services/{id}", created.id()).exchange()
                .expectStatus().isNoContent();

        List<CatalogServiceEvent> events = readCatalogEvents(created.id().toString(), 3);

        assertThat(events).hasSize(3);
        assertThat(events.get(0).name()).isEqualTo(created.name());
        assertThat(events.get(0).pricePerMessage()).isEqualByComparingTo("2.5");
        assertThat(events.get(1).pricePerMessage()).isEqualByComparingTo("4");
        assertThat(events.get(2).deleted()).isTrue();
    }

    /** Читает топик с начала, пока не наберёт {@code expected} событий с нужным ключом. */
    private List<CatalogServiceEvent> readCatalogEvents(String key, int expected) {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "catalog-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<CatalogServiceEvent> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(Topics.CATALOG_SERVICES));
            long deadline = System.currentTimeMillis() + 20_000;
            while (found.size() < expected && System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) {
                        found.add(codec.read(record.value(), CatalogServiceEvent.class));
                    }
                }
            }
        }
        return found;
    }
}
