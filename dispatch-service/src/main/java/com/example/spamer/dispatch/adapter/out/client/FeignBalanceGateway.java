package com.example.spamer.dispatch.adapter.out.client;

import com.example.spamer.dispatch.application.port.out.BalanceGateway;
import com.example.spamer.user.api.DebitRequest;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Синхронные вызовы user-service: Feign, балансировка через Eureka, Circuit Breaker. */
@Component
@RequiredArgsConstructor
public class FeignBalanceGateway implements BalanceGateway {

    private final UserClient users;

    @Override
    public BigDecimal debit(UUID userId, UUID operationId, BigDecimal amount) {
        return users.debit(userId, new DebitRequest(operationId, amount)).balance();
    }

    @Override
    public void ensureUserExists(UUID userId) {
        users.get(userId);
    }
}
