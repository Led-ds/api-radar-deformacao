package com.ass.br.apiradar.evidence.domain.model;

/**
 * Situação de confirmação da referência espacial em uma evidência publicada externa.
 */
public enum SpatialReferenceStatus {
    UNCONFIRMED("não confirmada"),
    PARTIALLY_DESCRIBED("parcialmente descrita"),
    CONFIRMED("confirmada");

    private final String labelPt;

    SpatialReferenceStatus(String labelPt) {
        this.labelPt = labelPt;
    }

    public String labelPt() {
        return labelPt;
    }
}
