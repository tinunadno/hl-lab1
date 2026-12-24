package com.example.spamer.dispatch.domain;

import java.util.UUID;

/** Деньги по операции {@code operationId} нужно вернуть пользователю {@code userId}. */
public record PendingRefund(UUID spamLogId, UUID userId, UUID operationId) {
}
