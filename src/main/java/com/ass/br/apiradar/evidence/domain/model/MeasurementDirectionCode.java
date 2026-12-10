package com.ass.br.apiradar.evidence.domain.model;

/**
 * Direção ou componente de medição estruturado de uma evidência publicada externa.
 */
public enum MeasurementDirectionCode {
    LINE_OF_SIGHT("linha de visada (LOS)"),
    PROJECTED_SURFACE_COMPONENT("componente de superfície projetado");

    private final String labelPt;

    MeasurementDirectionCode(String labelPt) {
        this.labelPt = labelPt;
    }

    public String labelPt() {
        return labelPt;
    }
}
