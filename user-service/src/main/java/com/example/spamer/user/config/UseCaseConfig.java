package com.example.spamer.user.config;

import com.example.spamer.common.kafka.KafkaSupportConfig;
import com.example.spamer.user.application.port.in.AuthenticateUseCase;
import com.example.spamer.user.application.port.in.BalanceUseCase;
import com.example.spamer.user.application.port.in.ManageUsersUseCase;
import com.example.spamer.user.application.port.in.SubscribeUseCase;
import com.example.spamer.user.application.port.in.SyncCatalogUseCase;
import com.example.spamer.user.application.port.out.BalanceLedger;
import com.example.spamer.user.application.port.out.CatalogReplica;
import com.example.spamer.user.application.port.out.NotificationSender;
import com.example.spamer.user.application.port.out.PasswordHasher;
import com.example.spamer.user.application.port.out.ReactiveTransactions;
import com.example.spamer.user.application.port.out.SubscriptionRepository;
import com.example.spamer.user.application.port.out.TokenIssuer;
import com.example.spamer.user.application.port.out.UserRepository;
import com.example.spamer.user.application.service.AuthenticationService;
import com.example.spamer.user.application.service.BalanceService;
import com.example.spamer.user.application.service.CatalogSyncService;
import com.example.spamer.user.application.service.SubscriptionService;
import com.example.spamer.user.application.service.UserManagementService;
import java.time.Clock;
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
    public ManageUsersUseCase manageUsersUseCase(UserRepository users, PasswordHasher passwords,
                                                 NotificationSender notifications,
                                                 ReactiveTransactions tx, Clock clock) {
        return new UserManagementService(users, passwords, notifications, tx, clock);
    }

    @Bean
    public AuthenticateUseCase authenticateUseCase(UserRepository users, PasswordHasher passwords,
                                                   TokenIssuer tokens) {
        return new AuthenticationService(users, passwords, tokens);
    }

    @Bean
    public BalanceUseCase balanceUseCase(UserRepository users, BalanceLedger ledger,
                                         NotificationSender notifications, ReactiveTransactions tx) {
        return new BalanceService(users, ledger, notifications, tx);
    }

    @Bean
    public SubscribeUseCase subscribeUseCase(CatalogReplica catalog, UserRepository users,
                                             SubscriptionRepository subscriptions,
                                             NotificationSender notifications,
                                             ReactiveTransactions tx, Clock clock) {
        return new SubscriptionService(catalog, users, subscriptions, notifications, tx, clock);
    }

    @Bean
    public SyncCatalogUseCase syncCatalogUseCase(CatalogReplica replica) {
        return new CatalogSyncService(replica);
    }
}
