package com.ass.br.apiradar.evidence.domain.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Interpretação técnica registrada por especialista sobre uma observação LOS, seu produto e QA.
 * Versionada e estruturalmente isolada: não muta medições ou métricas de qualidade brutas.
 */
public record TechnicalInterpretation(
        UUID id,
        UUID losObservationId,
        UUID insarProductId,
        UUID qualityAssessmentId,
        String conclusionText,
        String caveatsText,
        String authorName,
        String authorRole,
        int interpretationVersion,
        ReviewStatus reviewStatus,
        Instant createdAt,
        Instant updatedAt
) implements Serializable {

    public TechnicalInterpretation {
        requireNonNull(id, "id");
        requireNonNull(losObservationId, "losObservationId");
        requireNonNull(insarProductId, "insarProductId");
        requireNonNull(qualityAssessmentId, "qualityAssessmentId");
        conclusionText = requireNonBlank(conclusionText, "conclusionText");
        caveatsText = requireNonBlank(caveatsText, "caveatsText");
        authorName = requireNonBlank(authorName, "authorName");
        authorRole = (authorRole == null || authorRole.isBlank()) ? null : authorRole.trim();
        if (interpretationVersion < 1) {
            throw new IllegalArgumentException("interpretationVersion deve ser >= 1.");
        }
        requireNonNull(reviewStatus, "reviewStatus");
        requireNonNull(createdAt, "createdAt");
        requireNonNull(updatedAt, "updatedAt");
    }

    public TechnicalInterpretation withReviewStatus(ReviewStatus newStatus, Instant timestamp) {
        return new TechnicalInterpretation(
                id,
                losObservationId,
                insarProductId,
                qualityAssessmentId,
                conclusionText,
                caveatsText,
                authorName,
                authorRole,
                interpretationVersion,
                requireNonNull(newStatus, "newStatus"),
                createdAt,
                requireNonNull(timestamp, "timestamp")
        );
    }

    public TechnicalInterpretation nextVersion(
            UUID newId,
            String newConclusionText,
            String newCaveatsText,
            String newAuthorName,
            String newAuthorRole,
            Instant timestamp
    ) {
        return new TechnicalInterpretation(
                newId,
                losObservationId,
                insarProductId,
                qualityAssessmentId,
                newConclusionText,
                newCaveatsText,
                newAuthorName,
                newAuthorRole,
                interpretationVersion + 1,
                ReviewStatus.DRAFT,
                timestamp,
                timestamp
        );
    }
}
