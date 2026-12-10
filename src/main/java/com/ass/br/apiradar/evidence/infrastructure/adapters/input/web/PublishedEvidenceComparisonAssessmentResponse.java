package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.ComparisonReason;
import com.ass.br.apiradar.evidence.domain.model.EvaluatedComparisonCriteria;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAssessment;
import com.ass.br.apiradar.evidence.infrastructure.adapters.input.web.PublishedEvidenceResponse.ComparisonMetadataResponse;
import com.ass.br.apiradar.evidence.infrastructure.adapters.input.web.PublishedEvidenceResponse.ObservationResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PublishedEvidenceComparisonAssessmentResponse(
        String ruleVersion,
        String assessmentFingerprint,
        Instant evaluatedAt,
        String evaluationExecutionKey,
        String classification,
        List<ReasonResponse> reasons,
        EvidenceSummaryResponse leftEvidence,
        EvidenceSummaryResponse rightEvidence,
        EvaluatedComparisonCriteria evaluatedCriteria
) {
    public record ReasonResponse(
            String code,
            String category,
            String message
    ) {
        public static ReasonResponse fromDomain(ComparisonReason r) {
            return new ReasonResponse(r.code().name(), r.category().name(), r.message());
        }
    }

    public record SourceResponse(
            String bibliographicReference,
            String sourceUrl,
            String sourceLocation
    ) {
    }

    public record EvidenceSummaryResponse(
            UUID id,
            String evidenceOrigin,
            SourceResponse source,
            String spatialScopeText,
            String reportedPointOrArea,
            String sensorPlatform,
            String quantityMeasured,
            String measurementDirection,
            String reportedValueSummary,
            String unit,
            String observationPeriod,
            String signConvention,
            String spatialReference,
            String spatialReferenceStatus,
            String observationsAndLimitations,
            ComparisonMetadataResponse structuredMetadata,
            List<ObservationResponse> originalMeasurements
    ) {
        public static EvidenceSummaryResponse fromDomain(PublishedEvidence e) {
            return new EvidenceSummaryResponse(
                    e.id(),
                    e.evidenceOrigin().name(),
                    new SourceResponse(e.bibliographicReference(), e.sourceUrl(), e.sourceLocation()),
                    e.spatialScopeText(),
                    e.reportedPointOrArea(),
                    e.sensorPlatform(),
                    e.quantityMeasured(),
                    e.measurementDirection(),
                    e.reportedValueSummary(),
                    e.unit(),
                    e.observationPeriod(),
                    e.signConvention(),
                    e.spatialReference(),
                    e.spatialReferenceStatus().name(),
                    e.observationsAndLimitations(),
                    ComparisonMetadataResponse.fromDomain(e.comparisonMetadata()),
                    e.observations().stream().map(ObservationResponse::fromDomain).toList()
            );
        }
    }

    public static PublishedEvidenceComparisonAssessmentResponse fromDomain(
            PublishedEvidenceComparisonAssessment assessment
    ) {
        return new PublishedEvidenceComparisonAssessmentResponse(
                assessment.ruleVersion(),
                assessment.assessmentFingerprint(),
                Instant.now(),
                UUID.randomUUID().toString(),
                assessment.classification().name(),
                assessment.reasons().stream().map(ReasonResponse::fromDomain).toList(),
                EvidenceSummaryResponse.fromDomain(assessment.leftEvidence()),
                EvidenceSummaryResponse.fromDomain(assessment.rightEvidence()),
                assessment.evaluatedCriteria()
        );
    }
}
