package com.example.spamer.file.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.file.application.port.in.QueryFilesUseCase.FileContent;
import com.example.spamer.file.application.port.in.UploadFileUseCase.UploadCommand;
import com.example.spamer.file.application.port.out.BinaryStorage;
import com.example.spamer.file.application.port.out.FileMetadataRepository;
import com.example.spamer.file.application.port.out.NotificationSender;
import com.example.spamer.file.application.port.out.NotificationSender.Kind;
import com.example.spamer.file.application.port.out.TransactionRunner;
import com.example.spamer.file.application.service.FileService;
import com.example.spamer.file.domain.StoredFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Сценарии работы с файлами на портах в памяти: без MinIO, базы и Kafka. */
class FileServiceTest {

    static final TransactionRunner TX = new TransactionRunner() {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T readOnly(Supplier<T> work) {
            return work.get();
        }
    };

    final Metadata meta = new Metadata();
    final Storage storage = new Storage();
    final List<NotificationSender.Notification> sent = new ArrayList<>();
    final Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
    final FileService service = new FileService(meta, storage, sent::add, TX, clock, 100);

    final UUID aliceId = UUID.randomUUID();
    final CurrentUser alice = new CurrentUser(aliceId, "alice", "USER_FREE");
    final CurrentUser bob = new CurrentUser(UUID.randomUUID(), "bob", "USER_PRO");
    final CurrentUser boss = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

    private StoredFile upload(CurrentUser actor, UUID owner, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        return service.upload(new UploadCommand(owner, "note.txt", "text/plain", bytes.length,
                new ByteArrayInputStream(bytes)), actor);
    }

    @Test
    void uploadStoresBytesWithChecksumAndNotifiesOwner() throws Exception {
        StoredFile file = upload(alice, null, "hello");

        assertThat(file.ownerId()).isEqualTo(aliceId);
        assertThat(file.size()).isEqualTo(5);
        assertThat(file.uploadedAt()).isEqualTo(clock.instant());
        assertThat(file.objectKey()).isEqualTo(aliceId + "/" + file.id());
        assertThat(file.checksum()).isEqualTo(HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest("hello".getBytes(StandardCharsets.UTF_8))));
        assertThat(storage.objects.get(file.objectKey())).isEqualTo("hello".getBytes(StandardCharsets.UTF_8));
        assertThat(meta.rows).containsKey(file.id());
        assertThat(sent).singleElement().satisfies(n -> {
            assertThat(n.kind()).isEqualTo(Kind.FILE_UPLOADED);
            assertThat(n.userId()).isEqualTo(aliceId);
        });
    }

    @Test
    void onlySupervisorUploadsForSomeoneElse() {
        assertThatThrownBy(() -> upload(bob, aliceId, "x")).isInstanceOf(ForbiddenException.class);
        assertThat(storage.objects).isEmpty();

        assertThat(upload(boss, aliceId, "x").ownerId()).isEqualTo(aliceId);
    }

    @Test
    void invalidInputIsRejectedBeforeStorage() {
        assertThatThrownBy(() -> service.upload(new UploadCommand(null, " ", "text/plain", 1,
                new ByteArrayInputStream(new byte[1])), alice)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.upload(new UploadCommand(null, "big.bin", null, 101,
                new ByteArrayInputStream(new byte[101])), alice)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.upload(new UploadCommand(null, "empty", null, 0,
                new ByteArrayInputStream(new byte[0])), alice)).isInstanceOf(BusinessException.class);
        assertThat(storage.objects).isEmpty();
    }

    @Test
    void truncatedStreamIsRolledBack() {
        assertThatThrownBy(() -> service.upload(new UploadCommand(null, "a.txt", "text/plain", 10,
                new ByteArrayInputStream(new byte[4])), alice))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expected 10");
        assertThat(storage.objects).isEmpty();
        assertThat(meta.rows).isEmpty();
    }

    @Test
    void failedMetadataSaveRemovesStoredObject() {
        meta.failOnSave = true;
        assertThatThrownBy(() -> upload(alice, null, "data")).isInstanceOf(IllegalStateException.class);
        assertThat(storage.objects).isEmpty();
        assertThat(sent).isEmpty();
    }

    @Test
    void onlyOwnerOrSupervisorReadsFile() throws IOException {
        StoredFile file = upload(alice, null, "secret");

        assertThatThrownBy(() -> service.get(file.id(), bob)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.download(file.id(), bob)).isInstanceOf(ForbiddenException.class);

        FileContent content = service.download(file.id(), boss);
        try (InputStream in = content.stream()) {
            assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("secret");
        }
        assertThat(service.get(file.id(), alice).originalName()).isEqualTo("note.txt");
    }

    @Test
    void listIsLimitedToOwnFilesUnlessSupervisor() {
        upload(alice, null, "a");
        upload(alice, null, "b");
        upload(bob, null, "c");

        assertThat(service.list(null, 0, 10, alice)).hasSize(2);
        assertThat(service.count(null, alice)).isEqualTo(2);
        assertThatThrownBy(() -> service.list(bob.id(), 0, 10, alice)).isInstanceOf(ForbiddenException.class);
        assertThat(service.list(null, 0, 10, boss)).hasSize(3);
        assertThat(service.count(bob.id(), boss)).isEqualTo(1);
        assertThatThrownBy(() -> service.list(null, 0, 10, new CurrentUser(null, "svc", "SERVICE")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteRemovesMetadataAndObjectAndNotifies() {
        StoredFile file = upload(alice, null, "bye");
        sent.clear();

        assertThatThrownBy(() -> service.delete(file.id(), bob)).isInstanceOf(ForbiddenException.class);
        service.delete(file.id(), alice);

        assertThat(meta.rows).isEmpty();
        assertThat(storage.objects).isEmpty();
        assertThat(sent).singleElement().satisfies(n -> assertThat(n.kind()).isEqualTo(Kind.FILE_DELETED));
        assertThatThrownBy(() -> service.get(file.id(), alice)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteSurvivesStorageFailure() {
        StoredFile file = upload(alice, null, "keep");
        storage.failOnDelete = true;

        service.delete(file.id(), boss);

        assertThat(meta.rows).isEmpty();
    }

    static final class Metadata implements FileMetadataRepository {

        final Map<UUID, StoredFile> rows = new LinkedHashMap<>();
        boolean failOnSave;

        @Override
        public StoredFile save(StoredFile file) {
            if (failOnSave) {
                throw new IllegalStateException("db down");
            }
            rows.put(file.id(), file);
            return file;
        }

        @Override
        public Optional<StoredFile> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public List<StoredFile> findPage(UUID ownerId, int page, int size) {
            return rows.values().stream()
                    .filter(f -> ownerId == null || ownerId.equals(f.ownerId()))
                    .sorted(Comparator.comparing(StoredFile::uploadedAt).reversed())
                    .skip((long) page * size).limit(size).toList();
        }

        @Override
        public long count(UUID ownerId) {
            return rows.values().stream().filter(f -> ownerId == null || ownerId.equals(f.ownerId())).count();
        }

        @Override
        public void deleteById(UUID id) {
            rows.remove(id);
        }
    }

    static final class Storage implements BinaryStorage {

        final Map<String, byte[]> objects = new HashMap<>();
        boolean failOnDelete;

        @Override
        public void put(String key, InputStream content, long size, String contentType) {
            try {
                objects.put(key, content.readAllBytes());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public InputStream get(String key) {
            byte[] bytes = objects.get(key);
            if (bytes == null) {
                throw new NotFoundException("missing " + key);
            }
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void delete(String key) {
            if (failOnDelete) {
                throw new IllegalStateException("storage down");
            }
            objects.remove(key);
        }
    }
}
