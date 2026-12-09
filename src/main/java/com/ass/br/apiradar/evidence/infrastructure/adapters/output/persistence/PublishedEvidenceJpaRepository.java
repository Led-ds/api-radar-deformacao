package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PublishedEvidenceJpaRepository extends JpaRepository<PublishedEvidenceJpaEntity, UUID> {

    List<PublishedEvidenceJpaEntity> findAllByOrderByRegisteredAtAsc();
}
