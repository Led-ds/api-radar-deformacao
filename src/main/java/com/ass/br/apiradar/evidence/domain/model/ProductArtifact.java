package com.ass.br.apiradar.evidence.domain.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonBlank;
import static com.ass.br.apiradar.evidence.domain.model.DomainValidationSupport.requireNonNull;

/**
 * Referência catalogada a um artefato físico externo (GeoTIFF/JSON/PNG), sem armazenamento do binário no banco.
 */
public record ProductArtifact(
        UUID id,
        UUID insarProductId,
        String artifactName,
        ArtifactType artifactType,
        String storageUri,
        long sizeBytes,
        Sha256Checksum checksum,
        String crs,
        Double nodataValue,
        BigDecimal spatialResolutionMeters,
        Instant createdAt
) implements Serializable {

    public ProductArtifact {
        requireNonNull(id, "id");
        requireNonNull(insarProductId, "insarProductId");
        artifactName = requireNonBlank(artifactName, "artifactName");
        requireNonNull(artifactType, "artifactType");
        storageUri = requireNonBlank(storageUri, "storageUri");
        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("sizeBytes deve ser estritamente positivo.");
        }
        requireNonNull(checksum, "checksum");
        crs = (crs == null || crs.isBlank()) ? null : crs.trim();
        if (spatialResolutionMeters != null && spatialResolutionMeters.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("spatialResolutionMeters deve ser estritamente positivo quando informado.");
        }
        requireNonNull(createdAt, "createdAt");
    }
}
