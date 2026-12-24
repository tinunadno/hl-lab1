package com.example.spamer.user.adapter.in.messaging;

import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.kafka.EventCodec;
import com.example.spamer.events.RefundCommand;
import com.example.spamer.events.Topics;
import com.example.spamer.user.application.port.in.BalanceUseCase;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Команды возврата от dispatch-service. Возврат идемпотентен, поэтому повторная доставка
 * (at-least-once) безопасна. Офсет фиксируется только после успешной обработки: если
 * сервис упадёт посреди возврата, команда будет прочитана снова.
 */
@Component
@RequiredArgsConstructor
public class RefundCommandListener {

    private static final Logger log = LoggerFactory.getLogger(RefundCommandListener.class);
    static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final BalanceUseCase balances;
    private final EventCodec codec;

    @KafkaListener(topics = Topics.BILLING_REFUNDS)
    public void onRefund(String payload) {
        RefundCommand command = codec.read(payload, RefundCommand.class);
        try {
            var outcome = balances.refund(command.userId(), command.operationId()).block(TIMEOUT);
            log.info("Refund {} for user {}: refundedNow={}, balance={}", command.operationId(),
                    command.userId(), outcome.refundedNow(), outcome.balance());
        } catch (NotFoundException e) {
            // пользователя удалили — возвращать некому, повтор не поможет
            log.warn("Refund {} dropped: {}", command.operationId(), e.getMessage());
        }
    }
}
