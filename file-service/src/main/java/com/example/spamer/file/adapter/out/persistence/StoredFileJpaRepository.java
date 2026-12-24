package com.example.spamer.file.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoredFileJpaRepository extends JpaRepository<StoredFileJpaEntity, UUID> {

    Page<StoredFileJpaEntity> findByOwnerId(UUID ownerId, Pageable pageable);

    long countByOwnerId(UUID ownerId);
}
