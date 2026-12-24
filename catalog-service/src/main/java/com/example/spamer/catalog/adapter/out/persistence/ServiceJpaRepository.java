package com.example.spamer.catalog.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceJpaRepository extends JpaRepository<ServiceJpaEntity, UUID> {

    boolean existsByName(String name);
}
