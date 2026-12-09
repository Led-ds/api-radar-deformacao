package com.ass.br.apiradar.evidence.domain.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.immutableMap;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Medição quantitativa na Linha de Visada (LOS) vinculada obrigatoriamente ao produto e ao respectivo QA.
 * Não contém classificação automática nem projeção para deslocamento fora da geometria LOS.
 */
public record LosObservation(
        UUID id,
        UUID insarProductId,
        UUID qualityAssessmentId,
        ObservationGeometry location,
        BigDecimal losValue,
        LosUnit unit,
        Instant observationStart,
        Instant observationEnd,
        MeasurementComponent measurementComponent,
        Map<String, Object> acquisitionGeometry,
        BigDecimal uncertaintyValue,
        LosUnit uncertaintyUnit,
        Instant createdAt
) implements Serializable {

    public LosObservation {
        requireNonNull(id, "id");
        requireNonNull(insarProductId, "insarProductId");
        requireNonNull(qualityAssessmentId, "qualityAssessmentId");
        requireNonNull(location, "location");
        requireNonNull(losValue, "losValue");
        requireNonNull(unit, "unit");
        requireNonNull(observationStart, "observationStart");
        requireNonNull(observationEnd, "observationEnd");
        if (!observationEnd.isAfter(observationStart)) {
            throw new IllegalArgumentException("observationEnd deve ser estritamente posterior a observationStart.");
        }
        requireNonNull(measurementComponent, "measurementComponent");
        if (measurementComponent != MeasurementComponent.LOS) {
            throw new IllegalArgumentException("LosObservation exige measurementComponent = LOS.");
        }
        acquisitionGeometry = immutableMap(acquisitionGeometry);
        requireNonNull(uncertaintyValue, "uncertaintyValue");
        if (uncertaintyValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("uncertaintyValue não pode ser negativo.");
        }
        requireNonNull(uncertaintyUnit, "uncertaintyUnit");
        requireNonNull(createdAt, "createdAt");
    }
}
