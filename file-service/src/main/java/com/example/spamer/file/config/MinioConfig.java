package com.example.spamer.file.config;

import com.example.spamer.file.adapter.out.storage.MinioBinaryStorage;
import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    @Bean
    public MinioClient minioClient(@Value("${spamer.minio.endpoint}") String endpoint,
                                   @Value("${spamer.minio.access-key}") String accessKey,
                                   @Value("${spamer.minio.secret-key}") String secretKey) {
        return MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }

    @Bean
    public MinioBinaryStorage binaryStorage(MinioClient client,
                                            @Value("${spamer.files.bucket:spamer-files}") String bucket) {
        return new MinioBinaryStorage(client, bucket);
    }

    /** Бакет создаётся при старте, чтобы первая загрузка не падала на пустом MinIO. */
    @Bean
    public ApplicationRunner ensureBucket(MinioBinaryStorage storage) {
        return args -> storage.ensureBucket();
    }
}
