package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.MeasurementDirectionCode;
import com.ass.br.apiradar.evidence.domain.model.MeasurementQuantityCode;
import com.ass.br.apiradar.evidence.domain.model.MetadataConfirmationStatus;
import com.ass.br.apiradar.evidence.domain.model.PeriodGranularity;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonMetadata;
import com.ass.br.apiradar.evidence.domain.model.ReportedAreaType;
import com.ass.br.apiradar.evidence.domain.model.SignConventionPolarity;
import com.ass.br.apiradar.evidence.domain.model.SignConventionStatus;
import com.ass.br.apiradar.evidence.domain.model.SpatialReferenceStatus;
import com.ass.br.apiradar.evidence.domain.model.UnitDimensionCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreatePublishedEvidenceRequest(
        @NotBlank String bibliographicReference,
        @NotBlank String sourceUrl,
        @NotBlank String sourceLocation,
        @NotBlank String spatialScopeText,
        @NotBlank String reportedPointOrArea,
        String sensorPlatform,
        @NotBlank String quantityMeasured,
        @NotBlank String measurementDirection,
        @NotBlank String reportedValueSummary,
        @NotBlank String unit,
        @NotBlank String observationPeriod,
        @NotBlank String signConvention,
        @NotBlank String spatialReference,
        @NotNull SpatialReferenceStatus spatialReferenceStatus,
        @NotBlank String observationsAndLimitations,
        @Valid List<ObservationItemRequest> observations,
        MeasurementQuantityCode measurementQuantityCode,
        MeasurementDirectionCode measurementDirectionCode,
        UnitDimensionCode unitDimensionCode,
        String periodStartIso,
        String periodEndIso,
        PeriodGranularity periodGranularity,
        String reportedAreaCode,
        ReportedAreaType reportedAreaType,
        MetadataConfirmationStatus reportedAreaConfirmationStatus,
        String measurementReferenceId,
        SignConventionStatus signConventionStatus,
        SignConventionPolarity signConventionPolarity
) {
    public PublishedEvidenceComparisonMetadata toComparisonMetadata() {
        return new PublishedEvidenceComparisonMetadata(
                measurementQuantityCode,
                measurementDirectionCode,
                unitDimensionCode,
                periodStartIso,
                periodEndIso,
                periodGranularity,
                reportedAreaCode,
                reportedAreaType,
                reportedAreaConfirmationStatus,
                measurementReferenceId,
                signConventionStatus,
                signConventionPolarity
        );
    }
    public record ObservationItemRequest(
            Integer displayOrder,
            @NotBlank String valueText,
            @NotBlank String unit,
            @NotBlank String periodText,
            String notes
    ) {
    }
}
