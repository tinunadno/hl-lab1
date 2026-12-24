package com.example.spamer.dispatch.adapter.out.messaging;

import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.dispatch.application.port.out.RefundRequester;
import com.example.spamer.dispatch.domain.PendingRefund;
import com.example.spamer.events.RefundCommand;
import com.example.spamer.events.Topics;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Команда возврата в {@code billing.refunds}. Ключ — id пользователя: возвраты одного
 * пользователя обрабатываются по порядку. Метод ждёт подтверждения брокера ({@code acks=all},
 * запись на {@code min.insync.replicas} копий), поэтому принятая команда не потеряется даже
 * при падении одного брокера.
 */
@Component
@RequiredArgsConstructor
public class KafkaRefundRequester implements RefundRequester {

    private final EventPublisher publisher;

    @Override
    public void requestRefund(PendingRefund refund, String reason) {
        publisher.publish(Topics.BILLING_REFUNDS, refund.userId().toString(), new RefundCommand(
                refund.operationId(), refund.userId(), refund.spamLogId(), reason, Instant.now()));
    }
}
