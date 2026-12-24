package com.example.spamer.dispatch.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Запись журнала рассылки. Жизненный цикл отправки: QUEUED → SENT, или QUEUED → FAILED с
 * флагом «нужен возврат», который снимается, когда команда возврата принята Kafka.
 */
public final class SpamLog {

    private final UUID id;
    private UUID userId;
    private String victimContact;
    private String messageBody;
    private SpamStatus status;
    private Instant sentAt;
    private final UUID operationId;
    private boolean refundPending;
    private Set<UUID> proxyIds;

    private SpamLog(UUID id, UUID userId, String victimContact, String messageBody, SpamStatus status,
                    Instant sentAt, UUID operationId, boolean refundPending, Set<UUID> proxyIds) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = userId;
        this.victimContact = victimContact;
        this.messageBody = messageBody;
        this.status = status;
        this.sentAt = sentAt;
        this.operationId = operationId;
        this.refundPending = refundPending;
        this.proxyIds = proxyIds == null ? Set.of() : Set.copyOf(proxyIds);
    }

    /** Запись для новой рассылки: деньги ещё не списаны, сообщения не отправлены. */
    public static SpamLog queued(UUID userId, String victimContact, String messageBody,
                                 UUID operationId, Set<UUID> proxyIds) {
        return new SpamLog(UUID.randomUUID(), userId, victimContact, messageBody, SpamStatus.QUEUED,
                null, operationId, false, proxyIds);
    }

    /** Запись, созданная супервайзером вручную. */
    public static SpamLog manual(UUID userId, String victimContact, String messageBody, SpamStatus status) {
        return new SpamLog(UUID.randomUUID(), userId, victimContact, messageBody, status,
                null, null, false, Set.of());
    }

    public static SpamLog restore(UUID id, UUID userId, String victimContact, String messageBody,
                                  SpamStatus status, Instant sentAt, UUID operationId,
                                  boolean refundPending, Set<UUID> proxyIds) {
        return new SpamLog(id, userId, victimContact, messageBody, status, sentAt, operationId,
                refundPending, proxyIds);
    }

    public void markSent(Instant at) {
        this.status = SpamStatus.SENT;
        this.sentAt = at;
    }

    /** Рассылка сорвалась после списания: деньги нужно вернуть. */
    public void markFailedAwaitingRefund() {
        this.status = SpamStatus.FAILED;
        this.refundPending = true;
    }

    public void refundAccepted() {
        this.refundPending = false;
    }

    public void replaceWith(UUID userId, String victimContact, String messageBody, SpamStatus status) {
        this.userId = userId;
        this.victimContact = victimContact;
        this.messageBody = messageBody;
        this.status = status;
    }

    public void changeContact(String contact) {
        this.victimContact = contact;
    }

    public void changeBody(String body) {
        this.messageBody = body;
    }

    public void changeStatus(SpamStatus newStatus) {
        this.status = newStatus;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String victimContact() {
        return victimContact;
    }

    public String messageBody() {
        return messageBody;
    }

    public SpamStatus status() {
        return status;
    }

    public Instant sentAt() {
        return sentAt;
    }

    public UUID operationId() {
        return operationId;
    }

    public boolean refundPending() {
        return refundPending;
    }

    public Set<UUID> proxyIds() {
        return proxyIds;
    }
}
