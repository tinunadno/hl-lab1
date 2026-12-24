package com.example.spamer.user.adapter.out.persistence;

import com.example.spamer.user.application.port.out.SubscriptionRepository;
import com.example.spamer.user.domain.Subscription;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class R2dbcSubscriptionRepository implements SubscriptionRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Boolean> insertIfAbsent(Subscription s) {
        return db.sql("""
                        INSERT INTO user_service_subscriptions
                            (user_id, service_id, subscribed_at, discount_percent)
                        VALUES (:userId, :serviceId, :subscribedAt, :discount)
                        ON CONFLICT (user_id, service_id) DO NOTHING
                        """)
                .bind("userId", s.userId())
                .bind("serviceId", s.serviceId())
                .bind("subscribedAt", s.subscribedAt().atOffset(ZoneOffset.UTC))
                .bind("discount", s.discountPercent())
                .fetch().rowsUpdated()
                .map(rows -> rows > 0);
    }

    @Override
    public Mono<Void> promoteFreeToPro(UUID userId) {
        return db.sql("""
                        UPDATE users SET role = 'USER_PRO', updated_at = now()
                        WHERE id = :userId AND role = 'USER_FREE'
                        """)
                .bind("userId", userId)
                .fetch().rowsUpdated()
                .then();
    }
}
