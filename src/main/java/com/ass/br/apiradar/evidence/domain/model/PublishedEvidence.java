package com.ass.br.apiradar.evidence.domain.model;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Registro imutável de evidência publicada externa (Grupo A), mantida estruturalmente
 * separada da cadeia interna de processamento Radar++ (Grupo B).
 */
public record PublishedEvidence(
        UUID id,
        EvidenceOrigin evidenceOrigin,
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
        SpatialReferenceStatus spatialReferenceStatus,
        String observationsAndLimitations,
        Instant registeredAt,
        List<PublishedEvidenceObservation> observations,
        PublishedEvidenceComparisonMetadata comparisonMetadata
) {
    public PublishedEvidence {
        id = DomainValidationSupport.requireNonNull(id, "id");
        evidenceOrigin = DomainValidationSupport.requireNonNull(evidenceOrigin, "evidenceOrigin");
        if (evidenceOrigin != EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE) {
            throw new IllegalArgumentException(
                    "Evidências publicadas devem declarar origem EXTERNAL_PUBLISHED_EVIDENCE.");
        }
        bibliographicReference = DomainValidationSupport.requireNonBlank(bibliographicReference, "bibliographicReference");
        sourceUrl = DomainValidationSupport.requireNonBlank(sourceUrl, "sourceUrl");
        if (!sourceUrl.startsWith("http://") && !sourceUrl.startsWith("https://")) {
            throw new IllegalArgumentException("sourceUrl deve iniciar com http:// ou https://.");
        }
        sourceLocation = DomainValidationSupport.requireNonBlank(sourceLocation, "sourceLocation");
        spatialScopeText = DomainValidationSupport.requireNonBlank(spatialScopeText, "spatialScopeText");
        reportedPointOrArea = DomainValidationSupport.requireNonBlank(reportedPointOrArea, "reportedPointOrArea");
        sensorPlatform = (sensorPlatform == null || sensorPlatform.isBlank()) ? null : sensorPlatform.trim();
        quantityMeasured = DomainValidationSupport.requireNonBlank(quantityMeasured, "quantityMeasured");
        measurementDirection = DomainValidationSupport.requireNonBlank(measurementDirection, "measurementDirection");
        reportedValueSummary = DomainValidationSupport.requireNonBlank(reportedValueSummary, "reportedValueSummary");
        unit = DomainValidationSupport.requireNonBlank(unit, "unit");
        observationPeriod = DomainValidationSupport.requireNonBlank(observationPeriod, "observationPeriod");
        signConvention = DomainValidationSupport.requireNonBlank(signConvention, "signConvention");
        spatialReference = DomainValidationSupport.requireNonBlank(spatialReference, "spatialReference");
        spatialReferenceStatus = DomainValidationSupport.requireNonNull(spatialReferenceStatus, "spatialReferenceStatus");
        observationsAndLimitations = DomainValidationSupport.requireNonBlank(
                observationsAndLimitations, "observationsAndLimitations");
        registeredAt = DomainValidationSupport.requireNonNull(registeredAt, "registeredAt");

        if (observations == null || observations.isEmpty()) {
            throw new IllegalArgumentException("Ao menos uma observação/intervalo deve ser registrada na evidência.");
        }
        Set<Integer> seenOrders = new HashSet<>();
        for (PublishedEvidenceObservation observation : observations) {
            DomainValidationSupport.requireNonNull(observation, "observation");
            if (!seenOrders.add(observation.displayOrder())) {
                throw new IllegalArgumentException(
                        "displayOrder duplicado nas observações da evidência: " + observation.displayOrder());
            }
        }
        observations = List.copyOf(observations);
        comparisonMetadata = (comparisonMetadata == null)
                ? PublishedEvidenceComparisonMetadata.unstructured()
                : comparisonMetadata;
    }

    public PublishedEvidence(
            UUID id,
            EvidenceOrigin evidenceOrigin,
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
            SpatialReferenceStatus spatialReferenceStatus,
            String observationsAndLimitations,
            Instant registeredAt,
            List<PublishedEvidenceObservation> observations
    ) {
        this(
                id,
                evidenceOrigin,
                bibliographicReference,
                sourceUrl,
                sourceLocation,
                spatialScopeText,
                reportedPointOrArea,
                sensorPlatform,
                quantityMeasured,
                measurementDirection,
                reportedValueSummary,
                unit,
                observationPeriod,
                signConvention,
                spatialReference,
                spatialReferenceStatus,
                observationsAndLimitations,
                registeredAt,
                observations,
                PublishedEvidenceComparisonMetadata.unstructured()
        );
    }
}
