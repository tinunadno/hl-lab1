package com.example.spamer.dispatch.adapter.out.persistence;

import com.example.spamer.dispatch.domain.SpamStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "spam_log")
public class SpamLogJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 256)
    private String victimContact;

    @Column(columnDefinition = "text")
    private String messageBody;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SpamStatus status;

    private Instant sentAt;

    @Column(unique = true)
    private UUID operationId;

    @Column(nullable = false)
    private boolean refundPending;

    /** Прокси, выделенные под рассылку. Набор маленький, поэтому загружается сразу. */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "spam_log_proxy",
            joinColumns = @JoinColumn(name = "spam_log_id"),
            inverseJoinColumns = @JoinColumn(name = "proxy_id"))
    private Set<ProxyJpaEntity> proxies = new HashSet<>();
}
