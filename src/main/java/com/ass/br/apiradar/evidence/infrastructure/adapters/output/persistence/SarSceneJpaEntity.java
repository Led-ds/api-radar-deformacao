package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Polygon;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "sar_scenes", schema = "radar")
public class SarSceneJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "provider", nullable = false, length = 64)
    private String provider;

    @Column(name = "external_scene_id", nullable = false, length = 180)
    private String externalSceneId;

    @Column(name = "sensor", nullable = false, length = 64)
    private String sensor;

    @Column(name = "product_type", nullable = false, length = 32)
    private String productType;

    @Column(name = "beam_mode", nullable = false, length = 16)
    private String beamMode;

    @Column(name = "polarization", nullable = false, length = 32)
    private String polarization;

    @Column(name = "acquisition_start", nullable = false)
    private Instant acquisitionStart;

    @Column(name = "acquisition_end", nullable = false)
    private Instant acquisitionEnd;

    @Column(name = "relative_orbit", nullable = false)
    private Integer relativeOrbit;

    @Column(name = "orbit_direction", nullable = false, length = 16)
    private String orbitDirection;

    @Column(name = "footprint_wgs84", columnDefinition = "geometry(Polygon,4326)", nullable = false)
    private Polygon footprintWgs84;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_metadata", nullable = false)
    private Map<String, Object> sourceMetadata;

    @Column(name = "provenance_source", nullable = false, length = 160)
    private String provenanceSource;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SarSceneJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getExternalSceneId() { return externalSceneId; }
    public void setExternalSceneId(String externalSceneId) { this.externalSceneId = externalSceneId; }
    public String getSensor() { return sensor; }
    public void setSensor(String sensor) { this.sensor = sensor; }
    public String getProductType() { return productType; }
    public void setProductType(String productType) { this.productType = productType; }
    public String getBeamMode() { return beamMode; }
    public void setBeamMode(String beamMode) { this.beamMode = beamMode; }
    public String getPolarization() { return polarization; }
    public void setPolarization(String polarization) { this.polarization = polarization; }
    public Instant getAcquisitionStart() { return acquisitionStart; }
    public void setAcquisitionStart(Instant acquisitionStart) { this.acquisitionStart = acquisitionStart; }
    public Instant getAcquisitionEnd() { return acquisitionEnd; }
    public void setAcquisitionEnd(Instant acquisitionEnd) { this.acquisitionEnd = acquisitionEnd; }
    public Integer getRelativeOrbit() { return relativeOrbit; }
    public void setRelativeOrbit(Integer relativeOrbit) { this.relativeOrbit = relativeOrbit; }
    public String getOrbitDirection() { return orbitDirection; }
    public void setOrbitDirection(String orbitDirection) { this.orbitDirection = orbitDirection; }
    public Polygon getFootprintWgs84() { return footprintWgs84; }
    public void setFootprintWgs84(Polygon footprintWgs84) { this.footprintWgs84 = footprintWgs84; }
    public Map<String, Object> getSourceMetadata() { return sourceMetadata; }
    public void setSourceMetadata(Map<String, Object> sourceMetadata) { this.sourceMetadata = sourceMetadata; }
    public String getProvenanceSource() { return provenanceSource; }
    public void setProvenanceSource(String provenanceSource) { this.provenanceSource = provenanceSource; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
