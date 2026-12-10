package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PublishedEvidenceObservationJpaRepository extends JpaRepository<PublishedEvidenceObservationJpaEntity, UUID> {

    List<PublishedEvidenceObservationJpaEntity> findByPublishedEvidenceIdOrderByDisplayOrderAsc(UUID publishedEvidenceId);

    List<PublishedEvidenceObservationJpaEntity> findByPublishedEvidenceIdInOrderByPublishedEvidenceIdAscDisplayOrderAsc(
            Collection<UUID> publishedEvidenceIds);
}
