package com.example.spamer.dispatch.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CatalogOfferJpaRepository extends JpaRepository<CatalogOfferJpaEntity, UUID> {
}
