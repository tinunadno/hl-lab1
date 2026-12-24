package com.example.spamer.file.application.port.out;

import java.io.InputStream;

/** Объектное хранилище для содержимого файлов (MinIO / S3). */
public interface BinaryStorage {

    void put(String key, InputStream content, long size, String contentType);

    InputStream get(String key);

    void delete(String key);
}
