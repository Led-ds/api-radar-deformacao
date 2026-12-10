package com.ass.br.apiradar.evidence.domain.model;

import java.util.Arrays;

/**
 * Unidades físicas permitidas para medições na Linha de Visada (LOS).
 */
public enum LosUnit {
    MILLIMETERS("mm"),
    CENTIMETERS("cm"),
    RADIANS("rad"),
    MILLIMETERS_PER_YEAR("mm/yr");

    private final String code;

    LosUnit(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static LosUnit fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Unidade LOS não pode ser nula ou vazia.");
        }
        String normalized = code.trim();
        return Arrays.stream(values())
                .filter(u -> u.code.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unidade LOS não suportada: " + code));
    }
}
