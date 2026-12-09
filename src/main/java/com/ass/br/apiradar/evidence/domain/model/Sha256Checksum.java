package com.ass.br.apiradar.evidence.domain.model;

import java.io.Serializable;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Digest SHA-256 canônico em hexadecimal minúsculo (64 caracteres).
 */
public record Sha256Checksum(String value) implements Serializable {

    private static final Pattern HEX_64 = Pattern.compile("^[0-9a-f]{64}$");

    public Sha256Checksum {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Checksum SHA-256 não pode ser nulo ou vazio.");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!HEX_64.matcher(value).matches()) {
            throw new IllegalArgumentException("Checksum SHA-256 inválido: esperado 64 dígitos hexadecimais.");
        }
    }
}
