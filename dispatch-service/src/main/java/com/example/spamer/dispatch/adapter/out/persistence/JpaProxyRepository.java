package com.example.spamer.dispatch.adapter.out.persistence;

import com.example.spamer.dispatch.application.port.out.ProxyRepository;
import com.example.spamer.dispatch.domain.Proxy;
import com.example.spamer.dispatch.domain.ProxyStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaProxyRepository implements ProxyRepository {

    private final ProxyJpaRepository jpa;

    @Override
    public Proxy save(Proxy p) {
        ProxyJpaEntity row = jpa.findById(p.id()).orElseGet(ProxyJpaEntity::new);
        row.setId(p.id());
        row.setHost(p.host());
        row.setPort(p.port());
        row.setProtocol(p.protocol());
        row.setCountry(p.country());
        row.setStatus(p.status());
        row.setProviderId(p.providerId());
        return toDomain(jpa.save(row));
    }

    @Override
    public Optional<Proxy> findById(UUID id) {
        return jpa.findById(id).map(JpaProxyRepository::toDomain);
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
    public List<Proxy> findPage(int page, int size) {
        return jpa.findAll(PageRequest.of(page, size)).stream().map(JpaProxyRepository::toDomain).toList();
    }

    @Override
    public long count() {
        return jpa.count();
    }

    @Override
    public List<Proxy> findActive(int limit) {
        return jpa.findByStatus(ProxyStatus.ACTIVE, Limit.of(Math.max(1, limit))).stream()
                .map(JpaProxyRepository::toDomain)
                .toList();
    }

    static Proxy toDomain(ProxyJpaEntity e) {
        return Proxy.restore(e.getId(), e.getHost(), e.getPort(), e.getProtocol(), e.getCountry(),
                e.getStatus(), e.getProviderId());
    }
}
