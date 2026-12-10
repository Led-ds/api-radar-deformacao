package com.ass.br.apiradar.evidence.domain.model;

/**
 * Veredito derivado exclusivamente pelo motor de comparação do Radar++.
 */
public enum ComparisonClassification {
    NOT_DIRECTLY_COMPARABLE,
    INSUFFICIENT_DATA,
    COMPARABLE_UNDER_RECORDED_CONDITIONS
}
