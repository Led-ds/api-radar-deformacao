package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Entrada estrita para geração de ficha e PDF: recebe apenas os identificadores do par,
 * título opcional e fingerprint da avaliação exibida na tela. Rejeita classificação ou
 * motivos enviados pelo cliente.
 */
public class ComparisonSheetRequest {

    @NotEmpty(message = "Selecione duas evidências publicadas para montar a ficha.")
    @Size(min = 2, max = 2, message = "Selecione exatamente duas evidências publicadas para montar a ficha.")
    private List<UUID> evidenceIds;

    private String title;

    private String expectedAssessmentFingerprint;

    private String evaluationExecutionKey;

    public ComparisonSheetRequest() {
    }

    public ComparisonSheetRequest(List<UUID> evidenceIds, String title, String expectedAssessmentFingerprint) {
        this(evidenceIds, title, expectedAssessmentFingerprint, null);
    }

    public ComparisonSheetRequest(
            List<UUID> evidenceIds,
            String title,
            String expectedAssessmentFingerprint,
            String evaluationExecutionKey
    ) {
        this.evidenceIds = evidenceIds;
        this.title = title;
        this.expectedAssessmentFingerprint = expectedAssessmentFingerprint;
        this.evaluationExecutionKey = evaluationExecutionKey;
    }

    public List<UUID> evidenceIds() {
        return evidenceIds;
    }

    public void setEvidenceIds(List<UUID> evidenceIds) {
        this.evidenceIds = evidenceIds;
    }

    public String title() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    @JsonAnySetter
    public void rejectUnknownProperty(String key, Object value) {
        throw new IllegalArgumentException(
                "Campo não permitido na exportação da ficha: '" + key
                        + "'. Classificação e motivos são calculados exclusivamente pelo backend."
        );
    }
}
