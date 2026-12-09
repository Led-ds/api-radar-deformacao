package com.ass.br.apiradar.evidence.domain.model;

/**
 * Classificação estruturada da grandeza medida em evidência publicada externa.
 */
public enum MeasurementQuantityCode {
    CUMULATIVE_DISPLACEMENT("deslocamento acumulado"),
    ESTIMATED_RATE("taxa estimada");

    private final String labelPt;

    MeasurementQuantityCode(String labelPt) {
        this.labelPt = labelPt;
    }

    public String labelPt() {
        return labelPt;
    }
}
