package com.ass.br.apiradar.evidence.domain.model;

import java.util.UUID;

/**
 * Intervalo ou leitura reportada dentro de uma mesma evidência publicada externa,
 * permitindo preservar múltiplos subperíodos sem inventar precisão adicional.
 */
public record PublishedEvidenceObservation(
        UUID id,
        int displayOrder,
        String valueText,
        String unit,
        String periodText,
        String notes
) {
    public PublishedEvidenceObservation {
        id = DomainValidationSupport.requireNonNull(id, "id");
        if (displayOrder < 1) {
            throw new IllegalArgumentException("displayOrder deve ser maior ou igual a 1.");
        }
        valueText = DomainValidationSupport.requireNonBlank(valueText, "valueText");
        unit = DomainValidationSupport.requireNonBlank(unit, "unit");
        periodText = DomainValidationSupport.requireNonBlank(periodText, "periodText");
        notes = (notes == null || notes.isBlank()) ? null : notes.trim();
    }
}
