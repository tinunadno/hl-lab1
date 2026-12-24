package com.example.spamer.file.application.service;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ForbiddenException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.file.application.port.in.DeleteFileUseCase;
import com.example.spamer.file.application.port.in.QueryFilesUseCase;
import com.example.spamer.file.application.port.in.UploadFileUseCase;
import com.example.spamer.file.application.port.out.BinaryStorage;
import com.example.spamer.file.application.port.out.FileMetadataRepository;
import com.example.spamer.file.application.port.out.NotificationSender;
import com.example.spamer.file.application.port.out.NotificationSender.Kind;
import com.example.spamer.file.application.port.out.NotificationSender.Notification;
import com.example.spamer.file.application.port.out.TransactionRunner;
import com.example.spamer.file.domain.StoredFile;
import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Загрузка: байты пишутся в хранилище с подсчётом SHA-256 на лету, затем в транзакции сохраняются
 * метаданные. Если метаданные не сохранились, объект удаляется (компенсация), чтобы не было
 * «осиротевших» файлов в бакете.
 */
public class FileService implements UploadFileUseCase, QueryFilesUseCase, DeleteFileUseCase {

    private static final Logger log = Logger.getLogger(FileService.class.getName());

    private final FileMetadataRepository files;
    private final BinaryStorage storage;
    private final NotificationSender notifications;
    private final TransactionRunner tx;
    private final Clock clock;
    private final long maxSize;

    public FileService(FileMetadataRepository files, BinaryStorage storage, NotificationSender notifications,
                       TransactionRunner tx, Clock clock, long maxSize) {
        this.files = files;
        this.storage = storage;
        this.notifications = notifications;
        this.tx = tx;
        this.clock = clock;
        this.maxSize = maxSize;
    }

    @Override
    public StoredFile upload(UploadCommand cmd, CurrentUser actor) {
        UUID owner = cmd.ownerId() != null ? cmd.ownerId() : self(actor);
        if (!actor.isSupervisor() && !actor.owns(owner)) {
            throw new ForbiddenException("You can only upload files for yourself");
        }
        StoredFile.validate(cmd.name(), cmd.size(), maxSize);

        UUID id = UUID.randomUUID();
        String key = StoredFile.objectKey(owner, id);
        CountingDigestStream hashed = new CountingDigestStream(cmd.content(), sha256());
        storage.put(key, hashed, cmd.size(), cmd.contentType());
        if (hashed.count != cmd.size()) {
            safeDelete(key);
            throw new BusinessException("Received " + hashed.count + " bytes, expected " + cmd.size());
        }

        StoredFile file = StoredFile.upload(id, owner, cmd.name(), cmd.contentType(), cmd.size(), maxSize,
                HexFormat.of().formatHex(hashed.getMessageDigest().digest()), clock.instant());
        StoredFile saved;
        try {
            saved = tx.inTransaction(() -> files.save(file));
        } catch (RuntimeException e) {
            safeDelete(key);
            throw e;
        }
        notifications.send(new Notification(owner, Kind.FILE_UPLOADED, "Файл загружен",
                "Файл «" + saved.originalName() + "» (" + saved.size() + " байт) сохранён"));
        return saved;
    }

    @Override
    public StoredFile get(UUID id, CurrentUser actor) {
        return tx.readOnly(() -> accessible(id, actor));
    }

    @Override
    public List<StoredFile> list(UUID ownerFilter, int page, int size, CurrentUser actor) {
        UUID owner = visibleOwner(ownerFilter, actor);
        return tx.readOnly(() -> files.findPage(owner, page, size));
    }

    @Override
    public long count(UUID ownerFilter, CurrentUser actor) {
        UUID owner = visibleOwner(ownerFilter, actor);
        return tx.readOnly(() -> files.count(owner));
    }

    @Override
    public FileContent download(UUID id, CurrentUser actor) {
        StoredFile meta = get(id, actor);
        return new FileContent(meta, storage.get(meta.objectKey()));
    }

    @Override
    public void delete(UUID id, CurrentUser actor) {
        StoredFile file = tx.inTransaction(() -> {
            StoredFile found = accessible(id, actor);
            files.deleteById(found.id());
            return found;
        });
        safeDelete(file.objectKey());
        notifications.send(new Notification(file.ownerId(), Kind.FILE_DELETED, "Файл удалён",
                "Файл «" + file.originalName() + "» удалён"));
    }

    private StoredFile accessible(UUID id, CurrentUser actor) {
        StoredFile file = files.findById(id).orElseThrow(() -> NotFoundException.of("File", id));
        if (!actor.isSupervisor() && !actor.owns(file.ownerId())) {
            throw new ForbiddenException("You can only access your own files");
        }
        return file;
    }

    static UUID visibleOwner(UUID requested, CurrentUser actor) {
        if (actor.isSupervisor()) {
            return requested;
        }
        UUID self = self(actor);
        if (requested != null && !requested.equals(self)) {
            throw new ForbiddenException("You can only view your own files");
        }
        return self;
    }

    private static UUID self(CurrentUser actor) {
        if (actor.id() == null) {
            throw new ForbiddenException("Token does not belong to a user");
        }
        return actor.id();
    }

    private void safeDelete(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            log.log(Level.WARNING, "Object " + key + " was not removed from storage", e);
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Считает SHA-256 и число прочитанных байтов, пока хранилище читает поток. */
    static final class CountingDigestStream extends DigestInputStream {

        long count;

        CountingDigestStream(InputStream in, MessageDigest digest) {
            super(in, digest);
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0) {
                count++;
            }
            return b;
        }

        @Override
        public int read(byte[] buf, int off, int len) throws IOException {
            int n = super.read(buf, off, len);
            if (n > 0) {
                count += n;
            }
            return n;
        }
    }
}
