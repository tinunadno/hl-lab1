package com.example.spamer.dispatch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.spamer.common.error.BusinessException;
import com.example.spamer.common.error.DependencyUnavailableException;
import com.example.spamer.common.error.NotFoundException;
import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.application.policy.DispatchAccessPolicy;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase.SendCommand;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase.SendResult;
import com.example.spamer.dispatch.application.port.out.BalanceGateway;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.application.port.out.MessageSender;
import com.example.spamer.dispatch.application.port.out.NotificationSender;
import com.example.spamer.dispatch.application.port.out.NotificationSender.Kind;
import com.example.spamer.dispatch.application.port.out.ProxyRepository;
import com.example.spamer.dispatch.application.port.out.RefundRequester;
import com.example.spamer.dispatch.application.service.RefundService;
import com.example.spamer.dispatch.application.service.SpamSendService;
import com.example.spamer.dispatch.domain.CatalogOffer;
import com.example.spamer.dispatch.domain.Delivery;
import com.example.spamer.dispatch.domain.SpamStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Сага рассылки на подменённых портах: без базы, Kafka и HTTP. */
class SpamSendServiceTest {

    final CatalogReplica catalog = mock(CatalogReplica.class);
    final BalanceGateway balance = mock(BalanceGateway.class);
    final ProxyRepository proxies = mock(ProxyRepository.class);
    final MessageSender sender = mock(MessageSender.class);
    final NotificationSender notifications = mock(NotificationSender.class);
    final RefundRequester requester = mock(RefundRequester.class);
    final InMemoryStore.Logs logs = new InMemoryStore.Logs();
    final Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
    final RefundService refunds = new RefundService(requester, logs, InMemoryStore.TX);
    final SpamSendService service = new SpamSendService(new DispatchAccessPolicy(10), catalog, balance,
            logs, proxies, refunds, sender, notifications, InMemoryStore.TX, clock);

    final UUID userId = UUID.randomUUID();
    final UUID serviceId = UUID.randomUUID();
    final CurrentUser supervisor = new CurrentUser(UUID.randomUUID(), "boss", "SUPERVISOR");

    private void offer(String price, boolean active) {
        when(catalog.find(serviceId)).thenReturn(Optional.of(
                new CatalogOffer(serviceId, "svc", new BigDecimal(price), active)));
        when(proxies.findActive(anyInt())).thenReturn(List.of());
        when(sender.target()).thenReturn("http://receiver/inbox");
    }

    private SendCommand request(int count) {
        return new SendCommand(userId, serviceId, "t@example.com", "hi", count);
    }

    @Test
    void chargesSendsMarksSentAndNotifies() {
        offer("2.00", true);
        when(balance.debit(eq(userId), any(), any())).thenReturn(new BigDecimal("96.00"));
        when(sender.send(any(), any(), anyInt())).thenReturn(new Delivery(200, true, "{}", 3));

        SendResult res = service.send(request(2), supervisor);

        assertThat(res.status()).isEqualTo(SpamStatus.SENT);
        assertThat(res.charged()).isEqualByComparingTo("4.00");
        assertThat(res.remainingBalance()).isEqualByComparingTo("96.00");
        assertThat(res.delivered()).isEqualTo(2);
        assertThat(res.target()).isEqualTo("http://receiver/inbox");
        assertThat(logs.findById(res.spamLogId())).get().satisfies(entry -> {
            assertThat(entry.status()).isEqualTo(SpamStatus.SENT);
            assertThat(entry.sentAt()).isEqualTo(clock.instant());
            assertThat(entry.refundPending()).isFalse();
        });
        verify(sender, times(2)).send(any(), any(), anyInt());
        verify(requester, never()).requestRefund(any(), any());
        verify(notifications).send(org.mockito.ArgumentMatchers.argThat(n -> n.kind() == Kind.SPAM_SENT));
    }

    @Test
    void receiverRejectionMarksFailedRequestsRefundAndNotifies() {
        offer("2.00", true);
        when(balance.debit(eq(userId), any(), any())).thenReturn(new BigDecimal("98.00"));
        when(sender.send(any(), any(), anyInt())).thenReturn(new Delivery(503, false, "down", 1));

        assertThatThrownBy(() -> service.send(request(1), supervisor))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("HTTP 503");

        assertThat(logs.rows.values()).singleElement().satisfies(entry -> {
            assertThat(entry.status()).isEqualTo(SpamStatus.FAILED);
            assertThat(entry.refundPending()).isFalse();
        });
        verify(requester).requestRefund(org.mockito.ArgumentMatchers.argThat(r -> r.userId().equals(userId)), any());
        verify(notifications).send(org.mockito.ArgumentMatchers.argThat(n -> n.kind() == Kind.SPAM_FAILED));
    }

    @Test
    void refundStaysPendingWhileKafkaRejectsIt() {
        offer("1.00", true);
        when(balance.debit(eq(userId), any(), any())).thenThrow(
                new DependencyUnavailableException("user-service", new RuntimeException()));
        doThrow(new IllegalStateException("kafka down")).when(requester).requestRefund(any(), any());

        assertThatThrownBy(() -> service.send(request(1), supervisor))
                .isInstanceOf(DependencyUnavailableException.class);
        assertThat(logs.rows.values()).singleElement()
                .satisfies(entry -> assertThat(entry.refundPending()).isTrue());

        org.mockito.Mockito.reset(requester);
        assertThat(refunds.retryPending()).isEqualTo(1);
        assertThat(refunds.retryPending()).isZero();
        verify(sender, never()).send(any(), any(), anyInt());
    }

    @Test
    void refusedDebitLeavesNoJournalRow() {
        offer("5.00", true);
        when(balance.debit(eq(userId), any(), any())).thenThrow(new BusinessException("Insufficient"));

        assertThatThrownBy(() -> service.send(request(1), supervisor))
                .isInstanceOf(BusinessException.class);

        assertThat(logs.rows).isEmpty();
        verify(requester, never()).requestRefund(any(), any());
        verify(sender, never()).send(any(), any(), anyInt());
    }

    @Test
    void unknownOrInactiveServiceIsRejectedBeforeAnyWrite() {
        when(catalog.find(serviceId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.send(request(1), supervisor))
                .isInstanceOf(NotFoundException.class);

        offer("1.00", false);
        assertThatThrownBy(() -> service.send(request(1), supervisor))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not active");

        assertThat(logs.rows).isEmpty();
        verify(balance, never()).debit(any(), any(), any());
    }
}
