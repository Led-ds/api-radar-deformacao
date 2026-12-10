package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;

import java.time.Instant;
import java.util.UUID;

public record ComparisonAnalysisSummaryResponse(
        UUID id,
        Instant analyzedAt,
        String title,
        String regionSummary,
        UUID leftEvidenceId,
        UUID rightEvidenceId,
        String leftBibliographicReference,
        String rightBibliographicReference,
        String classification,
        String ruleVersion,
        String assessmentFingerprint,
        String evaluationExecutionKey,
        UUID previousAnalysisId
) {
    public static ComparisonAnalysisSummaryResponse fromDomain(PublishedEvidenceComparisonAnalysis domain) {
        return new ComparisonAnalysisSummaryResponse(
                domain.id(),
                domain.analyzedAt(),
                domain.title(),
                domain.regionSummary(),
                domain.leftEvidenceId(),
                domain.rightEvidenceId(),
                domain.leftBibliographicReference(),
                domain.rightBibliographicReference(),
                domain.classification().name(),
                domain.ruleVersion(),
                domain.assessmentFingerprint(),
                domain.evaluationExecutionKey(),
                domain.previousAnalysisId()
        );
    }
}
