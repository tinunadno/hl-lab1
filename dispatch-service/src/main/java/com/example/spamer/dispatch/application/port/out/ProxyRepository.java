package com.example.spamer.dispatch.application.port.out;

import com.example.spamer.dispatch.domain.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProxyRepository {

    Proxy save(Proxy proxy);

    Optional<Proxy> findById(UUID id);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    List<Proxy> findPage(int page, int size);

    long count();

    List<Proxy> findActive(int limit);
}
