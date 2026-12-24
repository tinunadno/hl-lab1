package com.example.spamer.dispatch.application.service;

import com.example.spamer.dispatch.application.port.in.RetryRefundsUseCase;
import com.example.spamer.dispatch.application.port.out.RefundRequester;
import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.domain.PendingRefund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Возвраты денег. Флаг {@code refund_pending} в журнале работает как outbox: пока Kafka не
 * подтвердила команду возврата, флаг стоит, и {@link #retryPending()} повторяет отправку.
 * Повтор безопасен: user-service возвращает деньги по {@code operationId} только один раз.
 */
public class RefundService implements RetryRefundsUseCase {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);
    static final int BATCH = 50;

    private final RefundRequester requester;
    private final SpamLogRepository logs;
    private final TransactionRunner tx;

    public RefundService(RefundRequester requester, SpamLogRepository logs, TransactionRunner tx) {
        this.requester = requester;
        this.logs = logs;
        this.tx = tx;
    }

    /** @return {@code true}, если команда принята и флаг снят */
    public boolean attempt(PendingRefund refund, String reason) {
        try {
            requester.requestRefund(refund, reason);
        } catch (RuntimeException e) {
            log.warn("Refund {} still pending: {}", refund.operationId(), e.getMessage());
            return false;
        }
        tx.run(() -> logs.findById(refund.spamLogId()).ifPresent(entry -> {
            entry.refundAccepted();
            logs.save(entry);
        }));
        return true;
    }

    @Override
    public int retryPending() {
        int accepted = 0;
        for (PendingRefund refund : tx.readOnly(() -> logs.findPendingRefunds(BATCH))) {
            if (attempt(refund, "retry")) {
                accepted++;
            }
        }
        return accepted;
    }
}
