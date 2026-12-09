package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonMetadata;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PublishedEvidenceResponse(
        UUID id,
        String evidenceOrigin,
        String evidenceOriginLabel,
        String bibliographicReference,
        String sourceUrl,
        String sourceLocation,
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
        String spatialReferenceStatusLabel,
        String observationsAndLimitations,
        Instant registeredAt,
        List<ObservationResponse> observations,
        ComparisonMetadataResponse comparisonMetadata
) {
    public record ComparisonMetadataResponse(
            String measurementQuantityCode,
            String measurementDirectionCode,
            String unitDimensionCode,
            String periodStartIso,
            String periodEndIso,
            String periodGranularity,
            String reportedAreaCode,
            String reportedAreaType,
            String reportedAreaConfirmationStatus,
            String measurementReferenceId,
            String signConventionStatus,
            String signConventionPolarity
    ) {
        public static ComparisonMetadataResponse fromDomain(PublishedEvidenceComparisonMetadata m) {
            return new ComparisonMetadataResponse(
                    m.measurementQuantityCode() != null ? m.measurementQuantityCode().name() : null,
                    m.measurementDirectionCode() != null ? m.measurementDirectionCode().name() : null,
                    m.unitDimensionCode() != null ? m.unitDimensionCode().name() : null,
                    m.periodStartIso(),
                    m.periodEndIso(),
                    m.periodGranularity() != null ? m.periodGranularity().name() : null,
                    m.reportedAreaCode(),
                    m.reportedAreaType() != null ? m.reportedAreaType().name() : null,
                    m.reportedAreaConfirmationStatus().name(),
                    m.measurementReferenceId(),
                    m.signConventionStatus().name(),
                    m.signConventionPolarity() != null ? m.signConventionPolarity().name() : null
            );
        }
    }
    public record ObservationResponse(
            UUID id,
            int displayOrder,
            String valueText,
            String unit,
            String periodText,
            String notes
    ) {
        public static ObservationResponse fromDomain(PublishedEvidenceObservation o) {
            return new ObservationResponse(o.id(), o.displayOrder(), o.valueText(), o.unit(), o.periodText(), o.notes());
        }
    }

    public static PublishedEvidenceResponse fromDomain(PublishedEvidence e) {
        return new PublishedEvidenceResponse(
                e.id(),
                e.evidenceOrigin().name(),
                e.evidenceOrigin().labelPt(),
                e.bibliographicReference(),
                e.sourceUrl(),
                e.sourceLocation(),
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
                e.spatialReferenceStatus().labelPt(),
                e.observationsAndLimitations(),
                e.registeredAt(),
                e.observations().stream().map(ObservationResponse::fromDomain).toList(),
                ComparisonMetadataResponse.fromDomain(e.comparisonMetadata())
        );
    }
}
