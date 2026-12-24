package com.example.spamer.dispatch.adapter.out.persistence;

import com.example.spamer.dispatch.domain.ProxyStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProxyJpaRepository extends JpaRepository<ProxyJpaEntity, UUID> {

    List<ProxyJpaEntity> findByStatus(ProxyStatus status, Limit limit);
}
