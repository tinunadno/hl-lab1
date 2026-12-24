package com.example.spamer.dispatch.domain;

import java.util.Objects;
import java.util.UUID;

/** Прокси из пула. {@code providerId} — сервис каталога, у которого прокси закуплен. */
public final class Proxy {

    private final UUID id;
    private String host;
    private int port;
    private ProxyProtocol protocol;
    private String country;
    private ProxyStatus status;
    private UUID providerId;

    private Proxy(UUID id, String host, int port, ProxyProtocol protocol, String country,
                  ProxyStatus status, UUID providerId) {
        this.id = Objects.requireNonNull(id, "id");
        this.host = host;
        this.port = port;
        this.protocol = protocol;
        this.country = country;
        this.status = status;
        this.providerId = providerId;
    }

    public static Proxy create(String host, int port, ProxyProtocol protocol, String country,
                               ProxyStatus status, UUID providerId) {
        return new Proxy(UUID.randomUUID(), host, port, protocol, country, status, providerId);
    }

    public static Proxy restore(UUID id, String host, int port, ProxyProtocol protocol,
                                String country, ProxyStatus status, UUID providerId) {
        return new Proxy(id, host, port, protocol, country, status, providerId);
    }

    public void replaceWith(String host, int port, ProxyProtocol protocol, String country,
                            ProxyStatus status, UUID providerId) {
        this.host = host;
        this.port = port;
        this.protocol = protocol;
        this.country = country;
        this.status = status;
        this.providerId = providerId;
    }

    public void moveTo(String newHost) {
        this.host = newHost;
    }

    public void changePort(int newPort) {
        this.port = newPort;
    }

    public void changeProtocol(ProxyProtocol newProtocol) {
        this.protocol = newProtocol;
    }

    public void changeCountry(String newCountry) {
        this.country = newCountry;
    }

    public void changeStatus(ProxyStatus newStatus) {
        this.status = newStatus;
    }

    public void changeProvider(UUID newProviderId) {
        this.providerId = newProviderId;
    }

    public UUID id() {
        return id;
    }

    public String host() {
        return host;
    }

    public int port() {
        return port;
    }

    public ProxyProtocol protocol() {
        return protocol;
    }

    public String country() {
        return country;
    }

    public ProxyStatus status() {
        return status;
    }

    public UUID providerId() {
        return providerId;
    }
}
