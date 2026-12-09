package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PublishedEvidenceComparisonAnalysisJpaRepository
        extends JpaRepository<PublishedEvidenceComparisonAnalysisJpaEntity, UUID> {

    Optional<PublishedEvidenceComparisonAnalysisJpaEntity> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    Optional<PublishedEvidenceComparisonAnalysisJpaEntity> findByOrganizationIdAndEvaluationExecutionKey(
            UUID organizationId,
            String evaluationExecutionKey
    );

    List<PublishedEvidenceComparisonAnalysisJpaEntity> findAllByOrganizationIdOrderByAnalyzedAtDescCreatedAtDesc(
            UUID organizationId
    );
}
