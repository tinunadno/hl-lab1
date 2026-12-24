package com.example.spamer.dispatch.application.port.in;

import com.example.spamer.dispatch.domain.Proxy;
import com.example.spamer.dispatch.domain.ProxyProtocol;
import com.example.spamer.dispatch.domain.ProxyStatus;
import java.util.List;
import java.util.UUID;

public interface ManageProxiesUseCase {

    Proxy create(ProxyCommand command);

    Proxy get(UUID id);

    List<Proxy> list(int page, int size);

    long count();

    Proxy replace(UUID id, ProxyCommand command);

    Proxy patch(UUID id, PatchProxyCommand command);

    void delete(UUID id);

    record ProxyCommand(String host, int port, ProxyProtocol protocol, String country,
                        ProxyStatus status, UUID providerId) {
    }

    /** {@code null} в поле означает «не менять». */
    record PatchProxyCommand(String host, Integer port, ProxyProtocol protocol, String country,
                             ProxyStatus status, UUID providerId) {
    }
}
