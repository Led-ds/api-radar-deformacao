package com.ass.br.apiradar.evidence.domain.model;

import java.util.List;

/**
 * Resultado completo e imutável da avaliação de comparabilidade entre duas evidências publicadas.
 */
public record PublishedEvidenceComparisonAssessment(
        String ruleVersion,
        String assessmentFingerprint,
        ComparisonClassification classification,
        List<ComparisonReason> reasons,
        PublishedEvidence leftEvidence,
        PublishedEvidence rightEvidence,
        EvaluatedComparisonCriteria evaluatedCriteria
) {
    public PublishedEvidenceComparisonAssessment {
        ruleVersion = DomainValidationSupport.requireNonBlank(ruleVersion, "ruleVersion");
        assessmentFingerprint = DomainValidationSupport.requireNonBlank(assessmentFingerprint, "assessmentFingerprint");
        classification = DomainValidationSupport.requireNonNull(classification, "classification");
        reasons = (reasons == null) ? List.of() : List.copyOf(reasons);
        leftEvidence = DomainValidationSupport.requireNonNull(leftEvidence, "leftEvidence");
        rightEvidence = DomainValidationSupport.requireNonNull(rightEvidence, "rightEvidence");
        evaluatedCriteria = DomainValidationSupport.requireNonNull(evaluatedCriteria, "evaluatedCriteria");
    }
}
