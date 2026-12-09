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
 * Evidência persistida de uma cena SAR e seus metadados orbitais e de proveniência.
 */
public record SarSceneEvidence(
        UUID id,
        String provider,
        String externalSceneId,
        String sensor,
        String productType,
        String beamMode,
        String polarization,
        Instant acquisitionStart,
        Instant acquisitionEnd,
        int relativeOrbit,
        OrbitDirection orbitDirection,
        PolygonGeometry footprint,
        Map<String, Object> sourceMetadata,
        String provenanceSource,
        Instant createdAt,
        Instant updatedAt
) implements Serializable {

    public SarSceneEvidence {
        requireNonNull(id, "id");
        provider = requireNonBlank(provider, "provider");
        externalSceneId = requireNonBlank(externalSceneId, "externalSceneId");
        sensor = requireNonBlank(sensor, "sensor");
        productType = requireNonBlank(productType, "productType");
        beamMode = requireNonBlank(beamMode, "beamMode");
        polarization = requireNonBlank(polarization, "polarization");
        requireNonNull(acquisitionStart, "acquisitionStart");
        requireNonNull(acquisitionEnd, "acquisitionEnd");
        if (acquisitionEnd.isBefore(acquisitionStart)) {
            throw new IllegalArgumentException("acquisitionEnd não pode preceder acquisitionStart.");
        }
        if (relativeOrbit <= 0) {
            throw new IllegalArgumentException("relativeOrbit deve ser estritamente positivo.");
        }
        requireNonNull(orbitDirection, "orbitDirection");
        requireNonNull(footprint, "footprint");
        sourceMetadata = immutableMap(sourceMetadata);
        provenanceSource = requireNonBlank(provenanceSource, "provenanceSource");
        requireNonNull(createdAt, "createdAt");
        requireNonNull(updatedAt, "updatedAt");
    }
}
