package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface InSarProductJpaRepository extends JpaRepository<InSarProductJpaEntity, UUID> {
    List<InSarProductJpaEntity> findByProcessingRunIdOrderByCreatedAtAsc(UUID processingRunId);
}
