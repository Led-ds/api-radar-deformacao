package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Entrada estrita para avaliação de comparabilidade no backend: aceita exclusivamente os IDs
 * das duas evidências persistidas, rejeitando qualquer tentativa de envio de veredito ou motivos pelo cliente.
 */
public class ComparisonAssessmentRequest {

    @NotNull(message = "leftEvidenceId é obrigatório.")
    private UUID leftEvidenceId;

    @NotNull(message = "rightEvidenceId é obrigatório.")
    private UUID rightEvidenceId;

    public ComparisonAssessmentRequest() {
    }

    public ComparisonAssessmentRequest(UUID leftEvidenceId, UUID rightEvidenceId) {
        this.leftEvidenceId = leftEvidenceId;
        this.rightEvidenceId = rightEvidenceId;
    }

    public UUID leftEvidenceId() {
        return leftEvidenceId;
    }

    public void setLeftEvidenceId(UUID leftEvidenceId) {
        this.leftEvidenceId = leftEvidenceId;
    }

    public UUID rightEvidenceId() {
        return rightEvidenceId;
    }

    public void setRightEvidenceId(UUID rightEvidenceId) {
        this.rightEvidenceId = rightEvidenceId;
    }

    @JsonAnySetter
    public void rejectUnknownProperty(String key, Object value) {
        throw new IllegalArgumentException(
                "Campo não permitido na avaliação: '" + key
                        + "'. Apenas leftEvidenceId e rightEvidenceId são aceitos."
        );
    }
}
