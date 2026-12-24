package com.example.spamer.user.adapter.in.web;

import com.example.spamer.user.api.BalanceResponse;
import com.example.spamer.user.api.DebitRequest;
import com.example.spamer.user.api.RefundRequest;
import com.example.spamer.user.application.port.in.BalanceUseCase;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Синхронное списание для dispatch-service (ответ «хватает ли денег» нужен сразу). Возврат
 * основным путём приходит командой из Kafka; HTTP-вариант оставлен для ручных операций.
 * Доступ — только служебный токен ({@code /internal/**} в SecurityConfig).
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/users/{id}/balance")
@RequiredArgsConstructor
public class InternalBalanceController {

    private final BalanceUseCase balances;

    @PostMapping("/debit")
    public Mono<BalanceResponse> debit(
            @PathVariable UUID id, @Valid @RequestBody DebitRequest req) {
        return balances.debit(id, req.operationId(), req.amount()).map(BalanceResponse::new);
    }

    @PostMapping("/refund")
    public Mono<BalanceResponse> refund(
            @PathVariable UUID id, @Valid @RequestBody RefundRequest req) {
        return balances.refund(id, req.operationId()).map(outcome -> new BalanceResponse(outcome.balance()));
    }
}
