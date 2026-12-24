package com.example.spamer.dispatch.adapter.out.persistence;

import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.domain.PendingRefund;
import com.example.spamer.dispatch.domain.SpamLog;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaSpamLogRepository implements SpamLogRepository {

    private final SpamLogJpaRepository jpa;
    private final ProxyJpaRepository proxies;

    @Override
    public SpamLog save(SpamLog log) {
        SpamLogJpaEntity row = jpa.findById(log.id()).orElseGet(SpamLogJpaEntity::new);
        row.setId(log.id());
        row.setUserId(log.userId());
        row.setVictimContact(log.victimContact());
        row.setMessageBody(log.messageBody());
        row.setStatus(log.status());
        row.setSentAt(log.sentAt());
        row.setOperationId(log.operationId());
        row.setRefundPending(log.refundPending());
        row.setProxies(new HashSet<>(proxies.findAllById(log.proxyIds())));
        return toDomain(jpa.save(row));
    }

    @Override
    public Optional<SpamLog> findById(UUID id) {
        return jpa.findById(id).map(JpaSpamLogRepository::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpa.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    @Override
    public List<SpamLog> findPage(int page, int size, UUID owner) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<SpamLogJpaEntity> rows = owner == null
                ? jpa.findAll(pageable)
                : jpa.findAllByUserId(owner, pageable);
        return rows.stream().map(JpaSpamLogRepository::toDomain).toList();
    }

    @Override
    public long count(UUID owner) {
        return owner == null ? jpa.count() : jpa.countByUserId(owner);
    }

    @Override
    public List<SpamLog> feed(UUID cursor, int limit, UUID owner) {
        Limit max = Limit.of(limit);
        List<SpamLogJpaEntity> rows;
        if (owner == null) {
            rows = cursor == null
                    ? jpa.findAllByOrderByIdAsc(max)
                    : jpa.findByIdGreaterThanOrderByIdAsc(cursor, max);
        } else {
            rows = cursor == null
                    ? jpa.findByUserIdOrderByIdAsc(owner, max)
                    : jpa.findByUserIdAndIdGreaterThanOrderByIdAsc(owner, cursor, max);
        }
        return rows.stream().map(JpaSpamLogRepository::toDomain).toList();
    }

    @Override
    public List<PendingRefund> findPendingRefunds(int limit) {
        return jpa.findByRefundPendingTrue(Limit.of(limit)).stream()
                .map(row -> new PendingRefund(row.getId(), row.getUserId(), row.getOperationId()))
                .toList();
    }

    static SpamLog toDomain(SpamLogJpaEntity e) {
        return SpamLog.restore(e.getId(), e.getUserId(), e.getVictimContact(), e.getMessageBody(),
                e.getStatus(), e.getSentAt(), e.getOperationId(), e.isRefundPending(),
                e.getProxies().stream().map(ProxyJpaEntity::getId).collect(Collectors.toSet()));
    }
}
