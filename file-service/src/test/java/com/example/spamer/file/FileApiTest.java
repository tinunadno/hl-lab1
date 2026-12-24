package com.example.spamer.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.common.security.JwtIssuerConfig;
import com.example.spamer.common.security.JwtTokenIssuer;
import com.example.spamer.events.NotificationEvent;
import com.example.spamer.events.NotificationTypes;
import com.example.spamer.events.Topics;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/** Весь путь: HTTP → MinIO + PostgreSQL → уведомление в Kafka. */
@SpringBootTest
@Testcontainers
@EmbeddedKafka(partitions = 1)
@Import(JwtIssuerConfig.class)
class FileApiTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Container
    // minio/minio снят с Docker Hub; Silo — S3-совместимый форк, Testcontainers 1.21.4
    // принимает его только как substitute для minio/minio.
    static final MinIOContainer MINIO = new MinIOContainer(
            DockerImageName.parse("pgsty/silo:RELEASE.2026-12-16T00-00-00Z")
                    .asCompatibleSubstituteFor("minio/minio"));

    @DynamicPropertySource
    static void minio(DynamicPropertyRegistry registry) {
        registry.add("spamer.minio.endpoint", MINIO::getS3URL);
        registry.add("spamer.minio.access-key", MINIO::getUserName);
        registry.add("spamer.minio.secret-key", MINIO::getPassword);
    }

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper json;
    @Autowired JwtTokenIssuer tokens;
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired EventCodec codec;

    MockMvc mvc;

    final UUID aliceId = UUID.randomUUID();
    final UUID bobId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, UUID id, String role) {
        return request.header(HttpHeaders.AUTHORIZATION,
                "Bearer " + tokens.issueForUser(id, "test-" + role, role).value());
    }

    private JsonNode upload(UUID as, String role, String name, byte[] bytes) throws Exception {
        String body = mvc.perform(as(multipart("/api/v1/files")
                                .file(new MockMultipartFile("file", name, "text/plain", bytes)), as, role))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void uploadDownloadAndDeleteLifecycle() throws Exception {
        byte[] bytes = "Привет, файл!".getBytes(StandardCharsets.UTF_8);
        String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));

        JsonNode created = upload(aliceId, "USER_FREE", "hello.txt", bytes);
        String id = created.get("id").asText();
        assertThat(created.get("ownerId").asText()).isEqualTo(aliceId.toString());
        assertThat(created.get("size").asLong()).isEqualTo(bytes.length);
        assertThat(created.get("sha256").asText()).isEqualTo(sha);

        byte[] downloaded = mvc.perform(as(get("/api/v1/files/" + id + "/content"), aliceId, "USER_FREE"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"" + sha + "\""))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(bytes.length)))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(bytes);

        mvc.perform(as(get("/api/v1/files/" + id), bobId, "USER_PRO")).andExpect(status().isForbidden());
        mvc.perform(as(get("/api/v1/files/" + id + "/content"), bobId, "USER_PRO"))
                .andExpect(status().isForbidden());
        mvc.perform(as(delete("/api/v1/files/" + id), bobId, "USER_PRO")).andExpect(status().isForbidden());

        mvc.perform(as(delete("/api/v1/files/" + id), aliceId, "USER_FREE")).andExpect(status().isNoContent());
        mvc.perform(as(get("/api/v1/files/" + id), aliceId, "USER_FREE")).andExpect(status().isNotFound());

        List<String> types = notificationTypes(aliceId, 2);
        assertThat(types).containsExactly(NotificationTypes.FILE_UPLOADED, NotificationTypes.FILE_DELETED);
    }

    @Test
    void listShowsOwnFilesAndSupervisorSeesAll() throws Exception {
        UUID carol = UUID.randomUUID();
        UUID dave = UUID.randomUUID();
        upload(carol, "USER_FREE", "a.txt", "a".getBytes(StandardCharsets.UTF_8));
        upload(carol, "USER_FREE", "b.txt", "b".getBytes(StandardCharsets.UTF_8));
        upload(dave, "USER_PRO", "c.txt", "c".getBytes(StandardCharsets.UTF_8));

        mvc.perform(as(get("/api/v1/files"), carol, "USER_FREE"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "2"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(as(get("/api/v1/files").param("ownerId", dave.toString()), carol, "USER_FREE"))
                .andExpect(status().isForbidden());

        UUID boss = UUID.randomUUID();
        mvc.perform(as(get("/api/v1/files").param("ownerId", dave.toString()), boss, "SUPERVISOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("c.txt")));
    }

    @Test
    void supervisorUploadsForUserButOthersCannot() throws Exception {
        UUID boss = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile("file", "x.txt", "text/plain", new byte[] {1, 2, 3});

        mvc.perform(as(multipart("/api/v1/files").file(file).param("ownerId", aliceId.toString()), boss, "SUPERVISOR"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId", is(aliceId.toString())));
        mvc.perform(as(multipart("/api/v1/files").file(file).param("ownerId", aliceId.toString()), bobId, "USER_PRO"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        mvc.perform(multipart("/api/v1/files")
                        .file(new MockMultipartFile("file", "x.txt", "text/plain", new byte[] {1})))
                .andExpect(status().isUnauthorized());
        mvc.perform(as(multipart("/api/v1/files")
                        .file(new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0])), aliceId, "USER_FREE"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(as(multipart("/api/v1/files"), aliceId, "USER_FREE"))
                .andExpect(status().isBadRequest());
        mvc.perform(as(get("/api/v1/files/" + UUID.randomUUID()), aliceId, "USER_FREE"))
                .andExpect(status().isNotFound());
    }

    private List<String> notificationTypes(UUID userId, int expected) {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "file-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<String> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(Topics.NOTIFICATIONS_FILES));
            long deadline = System.currentTimeMillis() + 20_000;
            while (found.size() < expected && System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (userId.toString().equals(record.key())) {
                        NotificationEvent event = codec.read(record.value(), NotificationEvent.class);
                        assertThat(event.source()).isEqualTo("file-service");
                        found.add(event.type());
                    }
                }
            }
        }
        return found;
    }
}
