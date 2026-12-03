package com.example.spamer.dispatch.client;

import com.example.spamer.user.api.BalanceResponse;
import com.example.spamer.user.api.DebitRequest;
import com.example.spamer.user.api.RefundRequest;
import com.example.spamer.user.api.UserResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Клиент user-service. DTO берутся из модуля {@code user-api}, общего с самим user-service. */
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/api/v1/users/{id}")
    UserResponse get(@PathVariable("id") UUID id);

    @PostMapping("/internal/v1/users/{id}/balance/debit")
    BalanceResponse debit(@PathVariable("id") UUID id, @RequestBody DebitRequest request);

    @PostMapping("/internal/v1/users/{id}/balance/refund")
    BalanceResponse refund(@PathVariable("id") UUID id, @RequestBody RefundRequest request);
}
