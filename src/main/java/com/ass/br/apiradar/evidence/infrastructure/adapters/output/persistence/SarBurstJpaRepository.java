package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SarBurstJpaRepository extends JpaRepository<SarBurstJpaEntity, UUID> {
    List<SarBurstJpaEntity> findBySarSceneIdOrderByRelativeBurstIdAsc(UUID sarSceneId);
}
