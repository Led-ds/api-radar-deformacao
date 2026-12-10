package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.EvaluatedComparisonCriteria;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;
import com.ass.br.apiradar.evidence.infrastructure.adapters.input.web.PublishedEvidenceComparisonAssessmentResponse.EvidenceSummaryResponse;
import com.ass.br.apiradar.evidence.infrastructure.adapters.input.web.PublishedEvidenceComparisonAssessmentResponse.ReasonResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ComparisonAnalysisDetailResponse(
        UUID id,
        Instant analyzedAt,
        String title,
        String regionSummary,
        String originGroup,
        String ruleVersion,
        String assessmentFingerprint,
        String evaluationExecutionKey,
        UUID previousAnalysisId,
        String classification,
        List<ReasonResponse> reasons,
        EvidenceSummaryResponse leftEvidence,
        EvidenceSummaryResponse rightEvidence,
        EvaluatedComparisonCriteria evaluatedCriteria,
        List<String> methodologicalGuardrails,
        boolean leftEvidenceAvailable,
        boolean rightEvidenceAvailable
) {
    public static ComparisonAnalysisDetailResponse fromDomain(
            PublishedEvidenceComparisonAnalysis domain,
            boolean leftEvidenceAvailable,
            boolean rightEvidenceAvailable
    ) {
        var snapshot = domain.assessmentSnapshot();
        return new ComparisonAnalysisDetailResponse(
                domain.id(),
                domain.analyzedAt(),
                domain.title(),
                domain.regionSummary(),
                "EXTERNAL_PUBLISHED_EVIDENCE",
                domain.ruleVersion(),
                domain.assessmentFingerprint(),
                domain.evaluationExecutionKey(),
                domain.previousAnalysisId(),
                domain.classification().name(),
                snapshot.reasons().stream().map(ReasonResponse::fromDomain).toList(),
                EvidenceSummaryResponse.fromDomain(snapshot.leftEvidence()),
                EvidenceSummaryResponse.fromDomain(snapshot.rightEvidence()),
                snapshot.evaluatedCriteria(),
                domain.methodologicalGuardrails(),
                leftEvidenceAvailable,
                rightEvidenceAvailable
        );
    }
}
