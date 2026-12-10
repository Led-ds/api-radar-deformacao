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
@Table(name = "insar_products", schema = "radar")
public class InSarProductJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "processing_run_id", nullable = false)
    private UUID processingRunId;

    @Column(name = "product_type", nullable = false, length = 48)
    private String productType;

    @Column(name = "temporal_start", nullable = false)
    private Instant temporalStart;

    @Column(name = "temporal_end", nullable = false)
    private Instant temporalEnd;

    @Column(name = "measurement_component", nullable = false, length = 32)
    private String measurementComponent;

    @Column(name = "crs", nullable = false, length = 64)
    private String crs;

    @Column(name = "unit", nullable = false, length = 32)
    private String unit;

    @Column(name = "coverage_wgs84", columnDefinition = "geometry(Polygon,4326)", nullable = false)
    private Polygon coverageWgs84;

    @Column(name = "product_version", nullable = false, length = 32)
    private String productVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "provenance_json", nullable = false)
    private Map<String, Object> provenanceJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected InSarProductJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getProcessingRunId() { return processingRunId; }
    public void setProcessingRunId(UUID processingRunId) { this.processingRunId = processingRunId; }
    public String getProductType() { return productType; }
    public void setProductType(String productType) { this.productType = productType; }
    public Instant getTemporalStart() { return temporalStart; }
    public void setTemporalStart(Instant temporalStart) { this.temporalStart = temporalStart; }
    public Instant getTemporalEnd() { return temporalEnd; }
    public void setTemporalEnd(Instant temporalEnd) { this.temporalEnd = temporalEnd; }
    public String getMeasurementComponent() { return measurementComponent; }
    public void setMeasurementComponent(String measurementComponent) { this.measurementComponent = measurementComponent; }
    public String getCrs() { return crs; }
    public void setCrs(String crs) { this.crs = crs; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Polygon getCoverageWgs84() { return coverageWgs84; }
    public void setCoverageWgs84(Polygon coverageWgs84) { this.coverageWgs84 = coverageWgs84; }
    public String getProductVersion() { return productVersion; }
    public void setProductVersion(String productVersion) { this.productVersion = productVersion; }
    public Map<String, Object> getProvenanceJson() { return provenanceJson; }
    public void setProvenanceJson(Map<String, Object> provenanceJson) { this.provenanceJson = provenanceJson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
