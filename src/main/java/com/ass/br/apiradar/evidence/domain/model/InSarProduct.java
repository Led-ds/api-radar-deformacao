package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.immutableMap;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Produto interferométrico derivado de uma execução de processamento, com componente físico e proveniência explícitos.
 */
public record InSarProduct(
        UUID id,
        UUID processingRunId,
        InSarProductType productType,
        Instant temporalStart,
        Instant temporalEnd,
        MeasurementComponent measurementComponent,
        String crs,
        String unit,
        PolygonGeometry coverage,
        String productVersion,
        Map<String, Object> provenance,
        Instant createdAt
) implements Serializable {

    public InSarProduct {
        requireNonNull(id, "id");
        requireNonNull(processingRunId, "processingRunId");
        requireNonNull(productType, "productType");
        requireNonNull(temporalStart, "temporalStart");
        requireNonNull(temporalEnd, "temporalEnd");
        if (!temporalEnd.isAfter(temporalStart)) {
            throw new IllegalArgumentException("temporalEnd deve ser estritamente posterior a temporalStart.");
        }
        requireNonNull(measurementComponent, "measurementComponent");
        crs = requireNonBlank(crs, "crs");
        unit = requireNonBlank(unit, "unit");
        requireNonNull(coverage, "coverage");
        productVersion = requireNonBlank(productVersion, "productVersion");
        provenance = immutableMap(provenance);
        requireNonNull(createdAt, "createdAt");
    }
}
