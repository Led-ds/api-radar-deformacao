package com.ass.br.apiradar.evidence.domain.model;

/**
 * Dimensão física estruturada da unidade reportada (sem conversão implícita).
 */
public enum UnitDimensionCode {
    LENGTH("comprimento"),
    LENGTH_PER_TIME("comprimento por tempo");

    private final String labelPt;

    UnitDimensionCode(String labelPt) {
        this.labelPt = labelPt;
    }

    public String labelPt() {
        return labelPt;
    }
}
