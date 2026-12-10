package com.ass.br.apiradar.evidence.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Registro histórico imutável de uma análise comparativa entre duas evidências publicadas.
 * Contém cópia integral da avaliação, dados originais, motivos e ressalvas necessários para
 * consulta e reemissão do PDF sem depender dos registros atuais.
 */
public record PublishedEvidenceComparisonAnalysis(
        UUID id,
        UUID organizationId,
        Instant analyzedAt,
        Instant createdAt,
        String title,
        String regionSummary,
        UUID leftEvidenceId,
        UUID rightEvidenceId,
        String leftBibliographicReference,
        String rightBibliographicReference,
        ComparisonClassification classification,
        String ruleVersion,
        String assessmentFingerprint,
        String evaluationExecutionKey,
        UUID previousAnalysisId,
        PublishedEvidenceComparisonAssessment assessmentSnapshot,
        List<String> methodologicalGuardrails
) {
    public PublishedEvidenceComparisonAnalysis {
        id = DomainValidationSupport.requireNonNull(id, "id");
        organizationId = DomainValidationSupport.requireNonNull(organizationId, "organizationId");
        analyzedAt = DomainValidationSupport.requireNonNull(analyzedAt, "analyzedAt");
        createdAt = DomainValidationSupport.requireNonNull(createdAt, "createdAt");
        title = DomainValidationSupport.requireNonBlank(title, "title");
        regionSummary = DomainValidationSupport.requireNonBlank(regionSummary, "regionSummary");
        leftEvidenceId = DomainValidationSupport.requireNonNull(leftEvidenceId, "leftEvidenceId");
        rightEvidenceId = DomainValidationSupport.requireNonNull(rightEvidenceId, "rightEvidenceId");
        if (leftEvidenceId.equals(rightEvidenceId)) {
            throw new IllegalArgumentException("As duas evidências da análise histórica devem ser distintas.");
        }
        leftBibliographicReference = DomainValidationSupport.requireNonBlank(
                leftBibliographicReference, "leftBibliographicReference");
        rightBibliographicReference = DomainValidationSupport.requireNonBlank(
                rightBibliographicReference, "rightBibliographicReference");
        classification = DomainValidationSupport.requireNonNull(classification, "classification");
        ruleVersion = DomainValidationSupport.requireNonBlank(ruleVersion, "ruleVersion");
        assessmentFingerprint = DomainValidationSupport.requireNonBlank(
                assessmentFingerprint, "assessmentFingerprint");
        evaluationExecutionKey = DomainValidationSupport.requireNonBlank(
                evaluationExecutionKey, "evaluationExecutionKey");
        assessmentSnapshot = DomainValidationSupport.requireNonNull(
                assessmentSnapshot, "assessmentSnapshot");
        methodologicalGuardrails = DomainValidationSupport.immutableStringList(methodologicalGuardrails);
        if (methodologicalGuardrails.isEmpty()) {
            throw new IllegalArgumentException("methodologicalGuardrails não pode estar vazio.");
        }
    }

    public static PublishedEvidenceComparisonAnalysis fromAssessment(
            UUID organizationId,
            String title,
            Instant analyzedAt,
            String evaluationExecutionKey,
            UUID previousAnalysisId,
            PublishedEvidenceComparisonAssessment assessment
    ) {
        DomainValidationSupport.requireNonNull(organizationId, "organizationId");
        DomainValidationSupport.requireNonNull(analyzedAt, "analyzedAt");
        DomainValidationSupport.requireNonNull(assessment, "assessment");

        PublishedEvidence left = assessment.leftEvidence();
        PublishedEvidence right = assessment.rightEvidence();
        if (left.id().equals(right.id())) {
            throw new IllegalArgumentException("As duas evidências da análise histórica devem ser distintas.");
        }

        String normalizedTitle = (title == null || title.isBlank())
                ? "Radar++ — Ficha Comparativa de Evidências Publicadas"
                : title.trim();
        String execKey = (evaluationExecutionKey == null || evaluationExecutionKey.isBlank())
                ? UUID.randomUUID().toString()
                : evaluationExecutionKey.trim();

        String leftRegion = left.spatialScopeText().trim();
        String rightRegion = right.spatialScopeText().trim();
        String regionSummary = leftRegion.equalsIgnoreCase(rightRegion)
                ? leftRegion
                : leftRegion + " × " + rightRegion;

        return new PublishedEvidenceComparisonAnalysis(
                UUID.randomUUID(),
                organizationId,
                analyzedAt,
                analyzedAt,
                normalizedTitle,
                regionSummary,
                left.id(),
                right.id(),
                left.bibliographicReference(),
                right.bibliographicReference(),
                assessment.classification(),
                assessment.ruleVersion(),
                assessment.assessmentFingerprint(),
                execKey,
                previousAnalysisId,
                assessment,
                PublishedEvidenceComparisonSheet.DEFAULT_GUARDRAILS
        );
    }

    public PublishedEvidenceComparisonSheet toComparisonSheet() {
        return new PublishedEvidenceComparisonSheet(
                title,
                analyzedAt,
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                assessmentSnapshot,
                methodologicalGuardrails,
                List.of(assessmentSnapshot.leftEvidence(), assessmentSnapshot.rightEvidence())
        );
    }
}
