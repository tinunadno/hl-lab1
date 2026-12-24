package com.example.spamer.notification.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, UUID> {

    Page<NotificationJpaEntity> findByUserId(UUID userId, Pageable pageable);

    Page<NotificationJpaEntity> findByUserIdAndReadAtIsNull(UUID userId, Pageable pageable);

    Page<NotificationJpaEntity> findByReadAtIsNull(Pageable pageable);

    long countByUserId(UUID userId);

    long countByUserIdAndReadAtIsNull(UUID userId);

    long countByReadAtIsNull();
}
