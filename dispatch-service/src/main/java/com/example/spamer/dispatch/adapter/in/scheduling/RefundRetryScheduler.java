package com.example.spamer.dispatch.adapter.in.scheduling;

import com.example.spamer.dispatch.application.port.in.RetryRefundsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** По расписанию досылает команды возврата, которые Kafka не приняла с первого раза. */
@Component
@RequiredArgsConstructor
public class RefundRetryScheduler {

    private final RetryRefundsUseCase refunds;

    @Scheduled(fixedDelayString = "${spamer.refund.retry-delay-ms:30000}")
    public void retryPending() {
        refunds.retryPending();
    }
}
