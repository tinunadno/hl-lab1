package com.example.spamer.notification.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notifications")
public class NotificationJpaEntity {

    /** Равен eventId сообщения из Kafka: первичный ключ отсекает повторную доставку. */
    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 64)
    private String type;

    @Column(nullable = false, length = 256)
    private String title;

    @Column(columnDefinition = "text")
    private String message;

    @Column(nullable = false, length = 64)
    private String source;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant readAt;
}
