package com.example.spamer.dispatch.config;

import com.example.spamer.common.kafka.KafkaSupportConfig;
import com.example.spamer.dispatch.application.policy.DispatchAccessPolicy;
import com.example.spamer.dispatch.application.port.in.ManageProxiesUseCase;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase;
import com.example.spamer.dispatch.application.port.in.SyncCatalogUseCase;
import com.example.spamer.dispatch.application.port.out.BalanceGateway;
import com.example.spamer.dispatch.application.port.out.CatalogReplica;
import com.example.spamer.dispatch.application.port.out.MessageSender;
import com.example.spamer.dispatch.application.port.out.NotificationSender;
import com.example.spamer.dispatch.application.port.out.ProxyRepository;
import com.example.spamer.dispatch.application.port.out.RefundRequester;
import com.example.spamer.dispatch.application.port.out.SpamLogRepository;
import com.example.spamer.dispatch.application.port.out.TransactionRunner;
import com.example.spamer.dispatch.application.service.CatalogSyncService;
import com.example.spamer.dispatch.application.service.ProxyService;
import com.example.spamer.dispatch.application.service.RefundService;
import com.example.spamer.dispatch.application.service.SpamLogService;
import com.example.spamer.dispatch.application.service.SpamSendService;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Сборка сценариев из портов. Только здесь application-слой встречается со Spring. */
@Configuration
@Import(KafkaSupportConfig.class)
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public DispatchAccessPolicy dispatchAccessPolicy(
            @Value("${spamer.limits.free-max-messages:10}") int freeMaxMessages) {
        return new DispatchAccessPolicy(freeMaxMessages);
    }

    @Bean
    public RefundService refundService(RefundRequester requester, SpamLogRepository logs,
                                       TransactionRunner tx) {
        return new RefundService(requester, logs, tx);
    }

    @Bean
    public SendSpamUseCase sendSpamUseCase(DispatchAccessPolicy policy, CatalogReplica catalog,
                                           BalanceGateway balance, SpamLogRepository logs,
                                           ProxyRepository proxies, RefundService refunds,
                                           MessageSender sender, NotificationSender notifications,
                                           TransactionRunner tx, Clock clock) {
        return new SpamSendService(policy, catalog, balance, logs, proxies, refunds, sender,
                notifications, tx, clock);
    }

    @Bean
    public ManageProxiesUseCase manageProxiesUseCase(ProxyRepository repo, CatalogReplica catalog,
                                                     TransactionRunner tx) {
        return new ProxyService(repo, catalog, tx);
    }

    @Bean
    public ManageSpamLogUseCase manageSpamLogUseCase(SpamLogRepository repo, BalanceGateway users,
                                                     DispatchAccessPolicy policy, TransactionRunner tx) {
        return new SpamLogService(repo, users, policy, tx);
    }

    @Bean
    public SyncCatalogUseCase syncCatalogUseCase(CatalogReplica replica, TransactionRunner tx) {
        return new CatalogSyncService(replica, tx);
    }
}
