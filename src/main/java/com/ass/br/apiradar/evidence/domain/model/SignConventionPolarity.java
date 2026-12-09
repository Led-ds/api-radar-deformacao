package com.ass.br.apiradar.evidence.domain.model;

/**
 * Polaridade estruturada da convenção de sinal reportada pelo artigo.
 */
public enum SignConventionPolarity {
    AWAY_FROM_SENSOR_NEGATIVE,
    AWAY_FROM_SENSOR_POSITIVE,
    SUBSIDENCE_NEGATIVE,
    SUBSIDENCE_POSITIVE,
    UNSPECIFIED;

    public boolean isOppositeOf(SignConventionPolarity other) {
        if (other == null || this == UNSPECIFIED || other == UNSPECIFIED) {
            return false;
        }
        return (this == AWAY_FROM_SENSOR_NEGATIVE && other == AWAY_FROM_SENSOR_POSITIVE)
                || (this == AWAY_FROM_SENSOR_POSITIVE && other == AWAY_FROM_SENSOR_NEGATIVE)
                || (this == SUBSIDENCE_NEGATIVE && other == SUBSIDENCE_POSITIVE)
                || (this == SUBSIDENCE_POSITIVE && other == SUBSIDENCE_NEGATIVE);
    }
}
