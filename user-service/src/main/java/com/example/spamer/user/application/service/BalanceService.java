package com.example.spamer.user.application.service;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.ConflictException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.user.application.port.in.BalanceUseCase;
import com.example.spamer.user.application.port.out.BalanceLedger;
import com.example.spamer.user.application.port.out.NotificationSender;
import com.example.spamer.user.application.port.out.NotificationSender.Kind;
import com.example.spamer.user.application.port.out.NotificationSender.Notification;
import com.example.spamer.user.application.port.out.ReactiveTransactions;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.domain.User;
import java.math.BigDecimal;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Идемпотентные списание и возврат. Первая запись операции в журнал решает, что делать:
 * <ul>
 *   <li>списание впервые — уменьшить баланс; повтор CHARGED — ничего; уже REFUNDED — 409;</li>
 *   <li>возврат после списания — вернуть сумму один раз; возврат без списания — запомнить
 *       REFUNDED, чтобы опоздавшее списание с тем же id уже не прошло.</li>
 * </ul>
 */
public class BalanceService implements BalanceUseCase {

    private final UserRepository users;
    private final BalanceLedger ledger;
    private final NotificationSender notifications;
    private final ReactiveTransactions tx;

    public BalanceService(UserRepository users, BalanceLedger ledger,
                          NotificationSender notifications, ReactiveTransactions tx) {
        this.users = users;
        this.ledger = ledger;
        this.notifications = notifications;
        this.tx = tx;
    }

    @Override
    public Mono<BigDecimal> debit(UUID userId, UUID operationId, BigDecimal amount) {
        return tx.inTransaction(find(userId)
                .then(ledger.recordOperation(operationId, userId, amount, BalanceLedger.CHARGED))
                .flatMap(isNew -> isNew ? charge(userId, amount) : checkRepeatedDebit(operationId))
                .then(balanceOf(userId)));
    }

    @Override
    public Mono<RefundOutcome> refund(UUID userId, UUID operationId) {
        Mono<RefundOutcome> work = find(userId)
                .then(ledger.recordOperation(operationId, userId, BigDecimal.ZERO, BalanceLedger.REFUNDED))
                .flatMap(isNew -> isNew ? Mono.just(false) : returnMoney(userId, operationId))
                .flatMap(refundedNow -> balanceOf(userId)
                        .map(balance -> new RefundOutcome(balance, refundedNow)));
        return tx.inTransaction(work).flatMap(outcome -> outcome.refundedNow()
                ? notifications.send(new Notification(userId, Kind.BALANCE_REFUNDED,
                                "Деньги возвращены",
                                "Рассылка не состоялась, деньги по операции " + operationId
                                        + " вернулись на баланс. Баланс: " + outcome.balance()))
                        .thenReturn(outcome)
                : Mono.just(outcome));
    }

    private Mono<User> find(UUID userId) {
        return users.findById(userId)
                .switchIfEmpty(Mono.error(() -> NotFoundException.of("User", userId)));
    }

    private Mono<Void> charge(UUID userId, BigDecimal amount) {
        return ledger.charge(userId, amount).flatMap(ok -> ok
                ? Mono.<Void>empty()
                : Mono.<Void>error(new BusinessException("Insufficient balance: need " + amount)));
    }

    private Mono<Void> checkRepeatedDebit(UUID operationId) {
        return ledger.statusOf(operationId).flatMap(status -> BalanceLedger.CHARGED.equals(status)
                ? Mono.<Void>empty()
                : Mono.<Void>error(new ConflictException("Operation already refunded: " + operationId)));
    }

    private Mono<Boolean> returnMoney(UUID userId, UUID operationId) {
        return ledger.markRefunded(operationId, userId).flatMap(changed -> changed
                ? ledger.returnAmount(userId, operationId).thenReturn(true)
                : Mono.just(false));
    }

    private Mono<BigDecimal> balanceOf(UUID userId) {
        return find(userId).map(User::balance);
    }
}
