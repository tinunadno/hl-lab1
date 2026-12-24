package com.example.spamer.dispatch.adapter.out.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpamLogJpaRepository extends JpaRepository<SpamLogJpaEntity, UUID> {

    List<SpamLogJpaEntity> findByIdGreaterThanOrderByIdAsc(UUID id, Limit limit);

    List<SpamLogJpaEntity> findAllByOrderByIdAsc(Limit limit);

    List<SpamLogJpaEntity> findByRefundPendingTrue(Limit limit);

    Page<SpamLogJpaEntity> findAllByUserId(UUID userId, Pageable pageable);

    long countByUserId(UUID userId);

    List<SpamLogJpaEntity> findByUserIdOrderByIdAsc(UUID userId, Limit limit);

    List<SpamLogJpaEntity> findByUserIdAndIdGreaterThanOrderByIdAsc(UUID userId, UUID id, Limit limit);
}
