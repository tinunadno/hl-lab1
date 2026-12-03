package com.example.spamer.dispatch.service;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.DependencyUnavailableException;
import com.example.spamer.dispatch.client.CatalogClient;
import com.example.spamer.dispatch.client.UserClient;
import com.example.spamer.dispatch.domain.SpamStatus;
import com.example.spamer.dispatch.dto.SpamSendRequest;
import com.example.spamer.dispatch.dto.SpamSendResponse;
import com.example.spamer.dispatch.service.SpamLogService.PendingRefund;
import com.example.spamer.user.api.DebitRequest;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class SpamSendService {

    private final CatalogClient catalog;
    private final UserClient users;
    private final SpamLogService logs;
    private final RefundService refunds;
    private final MessageSender sender;

    @Value("${spamer.sender.target-url}")
    private String target;

    public SpamSendResponse send(SpamSendRequest req) {
        CatalogClient.ServiceDto service = catalog.get(req.serviceId());
        if (!service.active()) {
            throw new BusinessException("Service is not active: " + service.name());
        }
        BigDecimal cost = service.pricePerMessage()
                .multiply(BigDecimal.valueOf(req.messageCount()));

        UUID operationId = UUID.randomUUID();
        UUID logId = logs.createQueued(req, operationId);
        PendingRefund refund = new PendingRefund(logId, req.userId(), operationId);

        BigDecimal remaining = debit(req.userId(), cost, refund);

        int delivered = 0;
        int lastStatus = 0;
        for (int i = 1; i <= req.messageCount(); i++) {
            MessageSender.SendResult result =
                    sender.send(req.victimContact(), req.messageBody(), i);
            lastStatus = result.httpStatus();
            if (!result.ok()) {
                compensate(refund);
                throw new BusinessException("Receiver rejected message " + i
                        + ": HTTP " + result.httpStatus()
                        + (result.responseSnippet() != null
                            ? " " + result.responseSnippet() : ""));
            }
            delivered++;
        }

        logs.markSent(logId);
        return new SpamSendResponse(
                logId, SpamStatus.SENT, cost, remaining, delivered, target, lastStatus);
    }

    private BigDecimal debit(UUID userId, BigDecimal cost, PendingRefund refund) {
        try {
            return users.debit(userId, new DebitRequest(refund.operationId(), cost))
                    .balance();
        } catch (DependencyUnavailableException e) {


            compensate(refund);
            throw e;
        } catch (RuntimeException e) {

            logs.discard(refund.spamLogId());
            throw e;
        }
    }

    private void compensate(PendingRefund refund) {
        logs.markFailedWithRefundPending(refund.spamLogId());
        refunds.attempt(refund);
    }
}
