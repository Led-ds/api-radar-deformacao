package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface ProcessingRunJpaRepository extends JpaRepository<ProcessingRunJpaEntity, UUID> {
    Optional<ProcessingRunJpaEntity> findByIdempotencyKey(String idempotencyKey);

    List<ProcessingRunJpaEntity> findByAoiIdOrderByCreatedAtDesc(UUID aoiId);
}
