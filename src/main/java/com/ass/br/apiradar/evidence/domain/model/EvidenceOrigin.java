package com.ass.br.apiradar.evidence.domain.model;

/**
 * Classificação explícita entre evidência publicada externa (Grupo A) e resultado produzido pelo Radar++ (Grupo B).
 */
public enum EvidenceOrigin {
    EXTERNAL_PUBLISHED_EVIDENCE("evidência publicada externa"),
    RADAR_PRODUCED_RESULT("resultado produzido pelo Radar++");

    private final String labelPt;

    EvidenceOrigin(String labelPt) {
        this.labelPt = labelPt;
    }

    public String labelPt() {
        return labelPt;
    }
}
