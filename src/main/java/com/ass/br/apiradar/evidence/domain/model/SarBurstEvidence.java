package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Evidência persistida de um burst elementar associado a uma cena SAR.
 */
public record SarBurstEvidence(
        UUID id,
        UUID sarSceneId,
        String externalBurstId,
        int relativeBurstId,
        String subswath,
        String polarization,
        Instant acquisitionTime,
        PolygonGeometry footprint,
        BigDecimal nominalAoiCoveragePct,
        Instant createdAt
) implements Serializable {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public SarBurstEvidence {
        requireNonNull(id, "id");
        requireNonNull(sarSceneId, "sarSceneId");
        externalBurstId = requireNonBlank(externalBurstId, "externalBurstId");
        if (relativeBurstId <= 0) {
            throw new IllegalArgumentException("relativeBurstId deve ser estritamente positivo.");
        }
        subswath = requireNonBlank(subswath, "subswath");
        polarization = requireNonBlank(polarization, "polarization");
        requireNonNull(acquisitionTime, "acquisitionTime");
        requireNonNull(footprint, "footprint");
        if (nominalAoiCoveragePct != null
                && (nominalAoiCoveragePct.compareTo(BigDecimal.ZERO) < 0
                || nominalAoiCoveragePct.compareTo(ONE_HUNDRED) > 0)) {
            throw new IllegalArgumentException("nominalAoiCoveragePct deve estar entre 0 e 100.");
        }
        requireNonNull(createdAt, "createdAt");
    }
}
