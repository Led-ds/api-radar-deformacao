package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Entrada estrita para registro no histórico de análises comparativas.
 * O cliente informa apenas o par, a identificação da avaliação exibida e título opcional;
 * classificação, motivos e ressalvas são sempre derivados no servidor.
 */
public class SaveComparisonAnalysisRequest {

    @NotNull(message = "leftEvidenceId é obrigatório.")
    private UUID leftEvidenceId;

    @NotNull(message = "rightEvidenceId é obrigatório.")
    private UUID rightEvidenceId;

    @NotBlank(message = "expectedAssessmentFingerprint é obrigatório para validar que a avaliação exibida permanece atual.")
    private String expectedAssessmentFingerprint;

    private String evaluationExecutionKey;

    private String title;

    public SaveComparisonAnalysisRequest() {
    }

    public SaveComparisonAnalysisRequest(
            UUID leftEvidenceId,
            UUID rightEvidenceId,
            String expectedAssessmentFingerprint,
            String evaluationExecutionKey,
            String title
    ) {
        this.leftEvidenceId = leftEvidenceId;
        this.rightEvidenceId = rightEvidenceId;
        this.expectedAssessmentFingerprint = expectedAssessmentFingerprint;
        this.evaluationExecutionKey = evaluationExecutionKey;
        this.title = title;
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

    public String expectedAssessmentFingerprint() {
        return expectedAssessmentFingerprint;
    }

    public void setExpectedAssessmentFingerprint(String expectedAssessmentFingerprint) {
        this.expectedAssessmentFingerprint = expectedAssessmentFingerprint;
    }

    public String evaluationExecutionKey() {
        return evaluationExecutionKey;
    }

    public void setEvaluationExecutionKey(String evaluationExecutionKey) {
        this.evaluationExecutionKey = evaluationExecutionKey;
    }

    public String title() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    @JsonAnySetter
    public void rejectUnknownProperty(String key, Object value) {
        throw new IllegalArgumentException(
                "Campo não permitido no salvamento da análise: '" + key
                        + "'. Veredito, motivos e dados do snapshot são gerados exclusivamente pelo servidor."
        );
    }
}
