package com.ass.br.apiradar.evidence.domain.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.immutableStringList;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Avaliação de qualidade geodésica e limitações de um produto InSAR.
 * Evidência técnica independente da observação LOS e da interpretação de especialista.
 */
public record ProductQualityAssessment(
        UUID id,
        UUID insarProductId,
        BigDecimal coherenceMin,
        BigDecimal coherenceMax,
        BigDecimal coherenceMean,
        long validPixels,
        long totalPixels,
        BigDecimal aoiCoveragePct,
        boolean phaseIntegrityValid,
        QualityVerdict qaVerdict,
        List<String> warnings,
        List<String> limitations,
        String ruleVersion,
        Instant assessedAt
) implements Serializable {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public ProductQualityAssessment {
        requireNonNull(id, "id");
        requireNonNull(insarProductId, "insarProductId");
        validateUnitInterval(coherenceMin, "coherenceMin");
        validateUnitInterval(coherenceMax, "coherenceMax");
        validateUnitInterval(coherenceMean, "coherenceMean");
        if (coherenceMin.compareTo(coherenceMean) > 0 || coherenceMean.compareTo(coherenceMax) > 0) {
            throw new IllegalArgumentException("Deve valer coherenceMin <= coherenceMean <= coherenceMax.");
        }
        if (totalPixels <= 0) {
            throw new IllegalArgumentException("totalPixels deve ser estritamente positivo.");
        }
        if (validPixels < 0 || validPixels > totalPixels) {
            throw new IllegalArgumentException("validPixels deve estar entre 0 e totalPixels.");
        }
        requireNonNull(aoiCoveragePct, "aoiCoveragePct");
        if (aoiCoveragePct.compareTo(BigDecimal.ZERO) < 0 || aoiCoveragePct.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException("aoiCoveragePct deve estar entre 0 e 100.");
        }
        requireNonNull(qaVerdict, "qaVerdict");
        warnings = immutableStringList(warnings);
        limitations = immutableStringList(limitations);
        ruleVersion = requireNonBlank(ruleVersion, "ruleVersion");
        requireNonNull(assessedAt, "assessedAt");
    }

    private static void validateUnitInterval(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(fieldName + " deve estar entre 0 e 1.");
        }
    }
}
