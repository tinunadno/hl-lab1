package com.example.spamer.notification.adapter.out.persistence;

import com.example.spamer.notification.application.port.out.NotificationRepository;
import com.example.spamer.notification.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaNotificationRepository implements NotificationRepository {

    private final NotificationJpaRepository jpa;

    @Override
    public boolean insertIfAbsent(Notification n) {
        if (jpa.existsById(n.id())) {
            return false;
        }
        jpa.save(toEntity(n));
        return true;
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return jpa.findById(id).map(JpaNotificationRepository::toDomain);
    }

    @Override
    public Notification save(Notification n) {
        return toDomain(jpa.save(toEntity(n)));
    }

    @Override
    public List<Notification> findPage(UUID userId, boolean unreadOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NotificationJpaEntity> rows;
        if (userId == null) {
            rows = unreadOnly ? jpa.findByReadAtIsNull(pageable) : jpa.findAll(pageable);
        } else {
            rows = unreadOnly
                    ? jpa.findByUserIdAndReadAtIsNull(userId, pageable)
                    : jpa.findByUserId(userId, pageable);
        }
        return rows.stream().map(JpaNotificationRepository::toDomain).toList();
    }

    @Override
    public long count(UUID userId, boolean unreadOnly) {
        if (userId == null) {
            return unreadOnly ? jpa.countByReadAtIsNull() : jpa.count();
        }
        return unreadOnly ? jpa.countByUserIdAndReadAtIsNull(userId) : jpa.countByUserId(userId);
    }

    static NotificationJpaEntity toEntity(Notification n) {
        NotificationJpaEntity e = new NotificationJpaEntity();
        e.setId(n.id());
        e.setUserId(n.userId());
        e.setType(n.type());
        e.setTitle(n.title());
        e.setMessage(n.message());
        e.setSource(n.source());
        e.setCreatedAt(n.createdAt());
        e.setReadAt(n.readAt());
        return e;
    }

    static Notification toDomain(NotificationJpaEntity e) {
        return Notification.restore(e.getId(), e.getUserId(), e.getType(), e.getTitle(),
                e.getMessage(), e.getSource(), e.getCreatedAt(), e.getReadAt());
    }
}
