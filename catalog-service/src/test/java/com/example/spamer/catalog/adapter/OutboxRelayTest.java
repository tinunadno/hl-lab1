package com.example.spamer.catalog.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.spamer.catalog.adapter.out.outbox.OutboxEventJpaEntity;
import com.example.spamer.catalog.adapter.out.outbox.OutboxEventJpaRepository;
import com.example.spamer.catalog.adapter.out.outbox.OutboxRelay;
import com.example.spamer.common.kafka.EventPublisher;
import com.example.spamer.common.kafka.EventPublisher.PublishFailedException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutboxRelayTest {

    final OutboxEventJpaRepository outbox = mock(OutboxEventJpaRepository.class);
    final EventPublisher publisher = mock(EventPublisher.class);
    final OutboxRelay relay = new OutboxRelay(outbox, publisher);

    private static OutboxEventJpaEntity event(long id) {
        OutboxEventJpaEntity e = new OutboxEventJpaEntity();
        e.setId(id);
        e.setTopic("catalog.services");
        e.setEventKey("key-" + id);
        e.setPayload("{\"n\":" + id + "}");
        e.setCreatedAt(Instant.now());
        return e;
    }

    @Test
    void rowIsDeletedOnlyAfterKafkaAcknowledged() {
        OutboxEventJpaEntity first = event(1);
        OutboxEventJpaEntity second = event(2);
        when(outbox.findTop100ByOrderByIdAsc()).thenReturn(List.of(first, second));

        relay.relay();

        verify(publisher).publishRaw("catalog.services", "key-1", "{\"n\":1}");
        verify(publisher).publishRaw("catalog.services", "key-2", "{\"n\":2}");
        verify(outbox).delete(first);
        verify(outbox).delete(second);
    }

    @Test
    void failureStopsTheBatchToKeepOrder() {
        OutboxEventJpaEntity first = event(1);
        OutboxEventJpaEntity second = event(2);
        when(outbox.findTop100ByOrderByIdAsc()).thenReturn(List.of(first, second));
        doThrow(new PublishFailedException("catalog.services", new RuntimeException("down")))
                .when(publisher).publishRaw(anyString(), eq("key-1"), anyString());

        assertThat(relay.relayBatch()).isZero();

        verify(outbox, never()).delete(first);
        verify(publisher, never()).publishRaw(anyString(), eq("key-2"), anyString());
    }
}
