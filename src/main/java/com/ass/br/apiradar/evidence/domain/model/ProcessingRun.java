package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.shared.domain.model.AoiId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.immutableMap;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Execução rastreável de processamento InSAR. Representa evento operacional e seus parâmetros,
 * não constituindo por si só aprovação científica de qualidade ou evidência de deformação.
 */
public record ProcessingRun(
        UUID id,
        AoiId aoiId,
        String insarJobId,
        UUID referenceSceneId,
        UUID secondarySceneId,
        UUID referenceBurstId,
        UUID secondaryBurstId,
        ProcessingRunModality modality,
        String pipelineName,
        String pipelineVersion,
        Map<String, Object> parameters,
        ProcessingRunStatus runStatus,
        String idempotencyKey,
        String correlationId,
        String failureReason,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) implements Serializable {

    public ProcessingRun {
        requireNonNull(id, "id");
        requireNonNull(aoiId, "aoiId");
        insarJobId = (insarJobId == null || insarJobId.isBlank()) ? null : insarJobId.trim();
        requireNonNull(referenceSceneId, "referenceSceneId");
        requireNonNull(secondarySceneId, "secondarySceneId");
        if (referenceSceneId.equals(secondarySceneId)) {
            throw new IllegalArgumentException("Uma execução InSAR exige cenas de referência e secundária distintas.");
        }
        if ((referenceBurstId == null) != (secondaryBurstId == null)) {
            throw new IllegalArgumentException("Bursts de referência e secundário devem ser ambos informados ou ambos nulos.");
        }
        if (referenceBurstId != null && referenceBurstId.equals(secondaryBurstId)) {
            throw new IllegalArgumentException("Bursts de referência e secundário devem ser distintos.");
        }
        requireNonNull(modality, "modality");
        pipelineName = requireNonBlank(pipelineName, "pipelineName");
        pipelineVersion = requireNonBlank(pipelineVersion, "pipelineVersion");
        parameters = immutableMap(parameters);
        requireNonNull(runStatus, "runStatus");
        idempotencyKey = requireNonBlank(idempotencyKey, "idempotencyKey");
        correlationId = requireNonBlank(correlationId, "correlationId");
        if (startedAt != null && completedAt != null && completedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("completedAt não pode preceder startedAt.");
        }
        requireNonNull(createdAt, "createdAt");
        requireNonNull(updatedAt, "updatedAt");
    }
}
