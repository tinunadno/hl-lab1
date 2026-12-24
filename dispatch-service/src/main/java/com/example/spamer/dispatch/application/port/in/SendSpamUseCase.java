package com.example.spamer.dispatch.application.port.in;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.domain.SpamStatus;
import java.math.BigDecimal;
import java.util.UUID;

public interface SendSpamUseCase {

    /**
     * Сага рассылки: цена из локальной копии каталога → запись QUEUED → синхронное списание в
     * user-service → отправка на приёмник → SENT. Если отправка сорвалась после списания,
     * запись становится FAILED, а команда возврата уходит в Kafka.
     */
    SendResult send(SendCommand command, CurrentUser actor);

    /** {@code userId == null} — клиент отправляет от своего имени. */
    record SendCommand(UUID userId, UUID serviceId, String victimContact, String messageBody,
                       int messageCount) {
    }

    record SendResult(UUID spamLogId, SpamStatus status, BigDecimal charged,
                      BigDecimal remainingBalance, int delivered, String target, int lastHttpStatus) {
    }
}
