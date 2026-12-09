package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface SarSceneJpaRepository extends JpaRepository<SarSceneJpaEntity, UUID> {
    Optional<SarSceneJpaEntity> findByProviderAndExternalSceneId(String provider, String externalSceneId);
}
