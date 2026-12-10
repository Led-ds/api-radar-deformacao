package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.locationtech.jts.geom.Polygon;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sar_bursts", schema = "radar")
public class SarBurstJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "sar_scene_id", nullable = false)
    private UUID sarSceneId;

    @Column(name = "external_burst_id", nullable = false, length = 180)
    private String externalBurstId;

    @Column(name = "relative_burst_id", nullable = false)
    private Integer relativeBurstId;

    @Column(name = "subswath", nullable = false, length = 8)
    private String subswath;

    @Column(name = "polarization", nullable = false, length = 16)
    private String polarization;

    @Column(name = "acquisition_time", nullable = false)
    private Instant acquisitionTime;

    @Column(name = "footprint_wgs84", columnDefinition = "geometry(Polygon,4326)", nullable = false)
    private Polygon footprintWgs84;

    @Column(name = "nominal_aoi_coverage_pct", precision = 5, scale = 2)
    private BigDecimal nominalAoiCoveragePct;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SarBurstJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getSarSceneId() { return sarSceneId; }
    public void setSarSceneId(UUID sarSceneId) { this.sarSceneId = sarSceneId; }
    public String getExternalBurstId() { return externalBurstId; }
    public void setExternalBurstId(String externalBurstId) { this.externalBurstId = externalBurstId; }
    public Integer getRelativeBurstId() { return relativeBurstId; }
    public void setRelativeBurstId(Integer relativeBurstId) { this.relativeBurstId = relativeBurstId; }
    public String getSubswath() { return subswath; }
    public void setSubswath(String subswath) { this.subswath = subswath; }
    public String getPolarization() { return polarization; }
    public void setPolarization(String polarization) { this.polarization = polarization; }
    public Instant getAcquisitionTime() { return acquisitionTime; }
    public void setAcquisitionTime(Instant acquisitionTime) { this.acquisitionTime = acquisitionTime; }
    public Polygon getFootprintWgs84() { return footprintWgs84; }
    public void setFootprintWgs84(Polygon footprintWgs84) { this.footprintWgs84 = footprintWgs84; }
    public BigDecimal getNominalAoiCoveragePct() { return nominalAoiCoveragePct; }
    public void setNominalAoiCoveragePct(BigDecimal nominalAoiCoveragePct) { this.nominalAoiCoveragePct = nominalAoiCoveragePct; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
