package com.example.spamer.file.adapter.out.storage;

import com.example.spamer.common.error.DependencyUnavailableException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.file.application.port.out.BinaryStorage;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Содержимое файлов в бакете MinIO (S3-совместимое API). */
public class MinioBinaryStorage implements BinaryStorage {

    private static final Logger log = LoggerFactory.getLogger(MinioBinaryStorage.class);
    static final String DEPENDENCY = "minio";

    private final MinioClient minio;
    private final String bucket;

    public MinioBinaryStorage(MinioClient minio, String bucket) {
        this.minio = minio;
        this.bucket = bucket;
    }

    /** Создаёт бакет, если его ещё нет. Вызывается при старте приложения. */
    public void ensureBucket() {
        try {
            if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("Created bucket {}", bucket);
            }
        } catch (Exception e) {
            throw new DependencyUnavailableException(DEPENDENCY, e);
        }
    }

    @Override
    public void put(String key, InputStream content, long size, String contentType) {
        try {
            PutObjectArgs.Builder args = PutObjectArgs.builder().bucket(bucket).object(key).stream(content, size, -1);
            if (contentType != null && !contentType.isBlank()) {
                args.contentType(contentType);
            }
            minio.putObject(args.build());
        } catch (Exception e) {
            throw new DependencyUnavailableException(DEPENDENCY, e);
        }
    }

    @Override
    public InputStream get(String key) {
        try {
            return minio.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new NotFoundException("File content not found: " + key);
            }
            throw new DependencyUnavailableException(DEPENDENCY, e);
        } catch (Exception e) {
            throw new DependencyUnavailableException(DEPENDENCY, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            throw new DependencyUnavailableException(DEPENDENCY, e);
        }
    }
}
