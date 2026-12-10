package com.ass.br.apiradar.evidence.domain.model;

/**
 * Motivo rastreável produzido pelo motor de comparação de evidências publicadas.
 */
public record ComparisonReason(
        ComparisonReasonCode code,
        ComparisonReasonCategory category,
        String message
) {
    public ComparisonReason {
        code = DomainValidationSupport.requireNonNull(code, "code");
        category = DomainValidationSupport.requireNonNull(category, "category");
        message = DomainValidationSupport.requireNonBlank(message, "message");
    }
}
