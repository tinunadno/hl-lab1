package com.example.spamer.dispatch.application.service;

import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.dispatch.application.port.in.ManageProxiesUseCase;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.application.port.out.ProxyRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.Proxy;
import java.util.List;
import java.util.UUID;

public class ProxyService implements ManageProxiesUseCase {

    private final ProxyRepository repo;
    private final CatalogReplica catalog;
    private final TransactionRunner tx;

    public ProxyService(ProxyRepository repo, CatalogReplica catalog, TransactionRunner tx) {
        this.repo = repo;
        this.catalog = catalog;
        this.tx = tx;
    }

    @Override
    public Proxy create(ProxyCommand c) {
        checkProvider(c.providerId());
        return tx.inTransaction(() -> repo.save(
                Proxy.create(c.host(), c.port(), c.protocol(), c.country(), c.status(), c.providerId())));
    }

    @Override
    public Proxy get(UUID id) {
        return tx.readOnly(() -> find(id));
    }

    @Override
    public List<Proxy> list(int page, int size) {
        return tx.readOnly(() -> repo.findPage(page, size));
    }

    @Override
    public long count() {
        return tx.readOnly(repo::count);
    }

    @Override
    public Proxy replace(UUID id, ProxyCommand c) {
        checkProvider(c.providerId());
        return tx.inTransaction(() -> {
            Proxy p = find(id);
            p.replaceWith(c.host(), c.port(), c.protocol(), c.country(), c.status(), c.providerId());
            return repo.save(p);
        });
    }

    @Override
    public Proxy patch(UUID id, PatchProxyCommand c) {
        checkProvider(c.providerId());
        return tx.inTransaction(() -> {
            Proxy p = find(id);
            if (c.host() != null) {
                p.moveTo(c.host());
            }
            if (c.port() != null) {
                p.changePort(c.port());
            }
            if (c.protocol() != null) {
                p.changeProtocol(c.protocol());
            }
            if (c.country() != null) {
                p.changeCountry(c.country());
            }
            if (c.status() != null) {
                p.changeStatus(c.status());
            }
            if (c.providerId() != null) {
                p.changeProvider(c.providerId());
            }
            return repo.save(p);
        });
    }

    @Override
    public void delete(UUID id) {
        tx.run(() -> {
            if (!repo.existsById(id)) {
                throw NotFoundException.of("Proxy", id);
            }
            repo.deleteById(id);
        });
    }

    /** Поставщик прокси — сервис каталога; проверяется по локальной копии, без сетевого вызова. */
    private void checkProvider(UUID providerId) {
        if (providerId != null && catalog.find(providerId).isEmpty()) {
            throw NotFoundException.of("Service", providerId);
        }
    }

    private Proxy find(UUID id) {
        return repo.findById(id).orElseThrow(() -> NotFoundException.of("Proxy", id));
    }
}
