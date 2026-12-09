package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_artifacts", schema = "radar")
public class ProductArtifactJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "insar_product_id", nullable = false)
    private UUID insarProductId;

    @Column(name = "artifact_name", nullable = false, length = 255)
    private String artifactName;

    @Column(name = "artifact_type", nullable = false, length = 48)
    private String artifactType;

    @Column(name = "storage_uri", columnDefinition = "text", nullable = false)
    private String storageUri;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "crs", length = 64)
    private String crs;

    @Column(name = "nodata_value")
    private Double nodataValue;

    @Column(name = "spatial_resolution_m", precision = 10, scale = 3)
    private BigDecimal spatialResolutionM;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProductArtifactJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getInsarProductId() { return insarProductId; }
    public void setInsarProductId(UUID insarProductId) { this.insarProductId = insarProductId; }
    public String getArtifactName() { return artifactName; }
    public void setArtifactName(String artifactName) { this.artifactName = artifactName; }
    public String getArtifactType() { return artifactType; }
    public void setArtifactType(String artifactType) { this.artifactType = artifactType; }
    public String getStorageUri() { return storageUri; }
    public void setStorageUri(String storageUri) { this.storageUri = storageUri; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getChecksumSha256() { return checksumSha256; }
    public void setChecksumSha256(String checksumSha256) { this.checksumSha256 = checksumSha256; }
    public String getCrs() { return crs; }
    public void setCrs(String crs) { this.crs = crs; }
    public Double getNodataValue() { return nodataValue; }
    public void setNodataValue(Double nodataValue) { this.nodataValue = nodataValue; }
    public BigDecimal getSpatialResolutionM() { return spatialResolutionM; }
    public void setSpatialResolutionM(BigDecimal spatialResolutionM) { this.spatialResolutionM = spatialResolutionM; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
