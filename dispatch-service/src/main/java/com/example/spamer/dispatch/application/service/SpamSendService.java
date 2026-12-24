package com.example.spamer.dispatch.application.service;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.DependencyUnavailableException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.application.policy.DispatchAccessPolicy;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase;
import com.example.spamer.dispatch.application.port.out.BalanceGateway;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.application.port.out.MessageSender;
import com.example.spamer.dispatch.application.port.out.NotificationSender;
import com.example.spamer.dispatch.application.port.out.NotificationSender.Kind;
import com.example.spamer.dispatch.application.port.out.NotificationSender.Notification;
import com.example.spamer.dispatch.application.port.out.ProxyRepository;
import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.CatalogOffer;
import com.example.spamer.dispatch.domain.Delivery;
import com.example.spamer.dispatch.domain.PendingRefund;
import com.example.spamer.dispatch.domain.Proxy;
import com.example.spamer.dispatch.domain.SpamLog;
import com.example.spamer.dispatch.domain.SpamStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class SpamSendService implements SendSpamUseCase {

    private final DispatchAccessPolicy policy;
    private final CatalogReplica catalog;
    private final BalanceGateway balance;
    private final SpamLogRepository logs;
    private final ProxyRepository proxies;
    private final RefundService refunds;
    private final MessageSender sender;
    private final NotificationSender notifications;
    private final TransactionRunner tx;
    private final Clock clock;

    public SpamSendService(DispatchAccessPolicy policy, CatalogReplica catalog, BalanceGateway balance,
                           SpamLogRepository logs, ProxyRepository proxies, RefundService refunds,
                           MessageSender sender, NotificationSender notifications,
                           TransactionRunner tx, Clock clock) {
        this.policy = policy;
        this.catalog = catalog;
        this.balance = balance;
        this.logs = logs;
        this.proxies = proxies;
        this.refunds = refunds;
        this.sender = sender;
        this.notifications = notifications;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public SendResult send(SendCommand request, CurrentUser actor) {
        SendCommand cmd = policy.authorizeSend(request, actor);
        CatalogOffer offer = catalog.find(cmd.serviceId())
                .orElseThrow(() -> NotFoundException.of("Service", cmd.serviceId()));
        offer.ensureActive();
        BigDecimal cost = offer.costOf(cmd.messageCount());

        UUID operationId = UUID.randomUUID();
        SpamLog entry = tx.inTransaction(() -> {
            Set<UUID> proxyIds = proxies.findActive(cmd.messageCount()).stream()
                    .map(Proxy::id)
                    .collect(Collectors.toSet());
            return logs.save(SpamLog.queued(cmd.userId(), cmd.victimContact(), cmd.messageBody(),
                    operationId, proxyIds));
        });
        PendingRefund refund = new PendingRefund(entry.id(), cmd.userId(), operationId);

        BigDecimal remaining = debit(cmd.userId(), cost, refund);

        int delivered = 0;
        int lastStatus = 0;
        for (int i = 1; i <= cmd.messageCount(); i++) {
            Delivery result = sender.send(cmd.victimContact(), cmd.messageBody(), i);
            lastStatus = result.httpStatus();
            if (!result.ok()) {
                String reason = "Receiver rejected message " + i + ": HTTP " + result.httpStatus()
                        + (result.responseSnippet() != null ? " " + result.responseSnippet() : "");
                compensate(refund, reason);
                notifications.send(new Notification(cmd.userId(), Kind.SPAM_FAILED,
                        "Рассылка не доставлена",
                        "Рассылка на " + cmd.victimContact() + " сорвалась (" + reason
                                + "). Списанные " + cost + " будут возвращены."));
                throw new BusinessException(reason);
            }
            delivered++;
        }

        tx.run(() -> logs.findById(entry.id()).ifPresent(saved -> {
            saved.markSent(clock.instant());
            logs.save(saved);
        }));
        notifications.send(new Notification(cmd.userId(), Kind.SPAM_SENT, "Рассылка отправлена",
                delivered + " сообщ. на " + cmd.victimContact() + ", списано " + cost
                        + ", остаток " + remaining));
        return new SendResult(entry.id(), SpamStatus.SENT, cost, remaining, delivered,
                sender.target(), lastStatus);
    }

    private BigDecimal debit(UUID userId, BigDecimal cost, PendingRefund refund) {
        try {
            return balance.debit(userId, refund.operationId(), cost);
        } catch (DependencyUnavailableException e) {
            // ответа нет: списание могло пройти, поэтому деньги возвращаем на всякий случай
            compensate(refund, "user-service unavailable during debit");
            throw e;
        } catch (RuntimeException e) {
            // user-service ответил отказом: денег не списано, запись не нужна
            tx.run(() -> logs.deleteById(refund.spamLogId()));
            throw e;
        }
    }

    private void compensate(PendingRefund refund, String reason) {
        tx.run(() -> logs.findById(refund.spamLogId()).ifPresent(entry -> {
            entry.markFailedAwaitingRefund();
            logs.save(entry);
        }));
        refunds.attempt(refund, reason);
    }
}
