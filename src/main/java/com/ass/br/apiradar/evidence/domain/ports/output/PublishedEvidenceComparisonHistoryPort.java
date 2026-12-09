package com.ass.br.apiradar.evidence.domain.ports.output;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para persistência e consulta do histórico imutável de análises comparativas.
 */
public interface PublishedEvidenceComparisonHistoryPort {

    PublishedEvidenceComparisonAnalysis save(PublishedEvidenceComparisonAnalysis analysis);

    Optional<PublishedEvidenceComparisonAnalysis> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<PublishedEvidenceComparisonAnalysis> findByOrganizationIdAndExecutionKey(
            UUID organizationId,
            String evaluationExecutionKey
    );

    List<PublishedEvidenceComparisonAnalysis> findAllByOrganizationIdOrderedByRecent(UUID organizationId);
}
