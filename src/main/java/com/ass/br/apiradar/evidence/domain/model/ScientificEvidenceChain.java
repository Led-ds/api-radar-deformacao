package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.shared.domain.model.AoiId;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Visão consolidada da cadeia de evidências científicas rastreáveis de uma execução InSAR.
 */
public record ScientificEvidenceChain(
        AoiId aoiId,
        SarSceneEvidence referenceScene,
        SarSceneEvidence secondaryScene,
        SarBurstEvidence referenceBurst,
        SarBurstEvidence secondaryBurst,
        ProcessingRun processingRun,
        List<InSarProduct> products,
        Map<UUID, List<ProductArtifact>> artifactsByProductId,
        Map<UUID, List<ProductQualityAssessment>> qualityAssessmentsByProductId,
        Map<UUID, List<LosObservation>> losObservationsByProductId,
        Map<UUID, List<TechnicalInterpretation>> interpretationsByObservationId
) implements Serializable {

    public ScientificEvidenceChain {
        requireNonNull(aoiId, "aoiId");
        requireNonNull(referenceScene, "referenceScene");
        requireNonNull(secondaryScene, "secondaryScene");
        requireNonNull(processingRun, "processingRun");
        products = products == null ? List.of() : List.copyOf(products);
        artifactsByProductId = immutableListMap(artifactsByProductId);
        qualityAssessmentsByProductId = immutableListMap(qualityAssessmentsByProductId);
        losObservationsByProductId = immutableListMap(losObservationsByProductId);
        interpretationsByObservationId = immutableListMap(interpretationsByObservationId);
    }

    private static <V> Map<UUID, List<V>> immutableListMap(Map<UUID, List<V>> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<UUID, List<V>> copy = new LinkedHashMap<>();
        source.forEach((k, v) -> copy.put(k, v == null ? List.of() : List.copyOf(v)));
        return Collections.unmodifiableMap(copy);
    }
}
