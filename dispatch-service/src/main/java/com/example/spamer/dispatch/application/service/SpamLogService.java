package com.example.spamer.dispatch.application.service;

import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.application.policy.DispatchAccessPolicy;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase;
import com.example.spamer.dispatch.application.port.out.BalanceGateway;
import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.SpamLog;
import java.util.List;
import java.util.UUID;

public class SpamLogService implements ManageSpamLogUseCase {

    private final SpamLogRepository repo;
    private final BalanceGateway users;
    private final DispatchAccessPolicy policy;
    private final TransactionRunner tx;

    public SpamLogService(SpamLogRepository repo, BalanceGateway users, DispatchAccessPolicy policy,
                          TransactionRunner tx) {
        this.repo = repo;
        this.users = users;
        this.policy = policy;
        this.tx = tx;
    }

    @Override
    public SpamLog create(SpamLogCommand c) {
        users.ensureUserExists(c.userId());
        return tx.inTransaction(() -> repo.save(
                SpamLog.manual(c.userId(), c.victimContact(), c.messageBody(), c.status())));
    }

    @Override
    public SpamLog get(UUID id, CurrentUser actor) {
        SpamLog found = tx.readOnly(() -> find(id));
        policy.checkCanRead(found.userId(), actor);
        return found;
    }

    @Override
    public List<SpamLog> list(int page, int size, CurrentUser actor) {
        UUID owner = policy.visibleOwner(actor);
        return tx.readOnly(() -> repo.findPage(page, size, owner));
    }

    @Override
    public long count(CurrentUser actor) {
        UUID owner = policy.visibleOwner(actor);
        return tx.readOnly(() -> repo.count(owner));
    }

    @Override
    public FeedPage<SpamLog> feed(UUID cursor, int size, CurrentUser actor) {
        UUID owner = policy.visibleOwner(actor);
        List<SpamLog> rows = tx.readOnly(() -> repo.feed(cursor, size + 1, owner));
        String next = null;
        if (rows.size() > size) {
            next = rows.get(size - 1).id().toString();
            rows = rows.subList(0, size);
        }
        return new FeedPage<>(List.copyOf(rows), next);
    }

    @Override
    public SpamLog replace(UUID id, SpamLogCommand c) {
        users.ensureUserExists(c.userId());
        return tx.inTransaction(() -> {
            SpamLog entry = find(id);
            entry.replaceWith(c.userId(), c.victimContact(), c.messageBody(), c.status());
            return repo.save(entry);
        });
    }

    @Override
    public SpamLog patch(UUID id, PatchSpamLogCommand c) {
        return tx.inTransaction(() -> {
            SpamLog entry = find(id);
            if (c.victimContact() != null) {
                entry.changeContact(c.victimContact());
            }
            if (c.messageBody() != null) {
                entry.changeBody(c.messageBody());
            }
            if (c.status() != null) {
                entry.changeStatus(c.status());
            }
            return repo.save(entry);
        });
    }

    @Override
    public void delete(UUID id) {
        tx.run(() -> {
            if (!repo.existsById(id)) {
                throw NotFoundException.of("SpamLog", id);
            }
            repo.deleteById(id);
        });
    }

    private SpamLog find(UUID id) {
        return repo.findById(id).orElseThrow(() -> NotFoundException.of("SpamLog", id));
    }
}
