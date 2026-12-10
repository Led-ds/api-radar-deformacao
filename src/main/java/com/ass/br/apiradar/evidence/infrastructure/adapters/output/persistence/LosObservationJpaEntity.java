package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Geometry;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "los_observations", schema = "radar")
public class LosObservationJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "insar_product_id", nullable = false)
    private UUID insarProductId;

    @Column(name = "quality_assessment_id", nullable = false)
    private UUID qualityAssessmentId;

    @Column(name = "location_wgs84", columnDefinition = "geometry(Geometry,4326)", nullable = false)
    private Geometry locationWgs84;

    @Column(name = "los_value", nullable = false, precision = 12, scale = 4)
    private BigDecimal losValue;

    @Column(name = "unit", nullable = false, length = 16)
    private String unit;

    @Column(name = "observation_start", nullable = false)
    private Instant observationStart;

    @Column(name = "observation_end", nullable = false)
    private Instant observationEnd;

    @Column(name = "measurement_component", nullable = false, length = 16)
    private String measurementComponent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "acquisition_geometry_json", nullable = false)
    private Map<String, Object> acquisitionGeometryJson;

    @Column(name = "uncertainty_value", nullable = false, precision = 12, scale = 4)
    private BigDecimal uncertaintyValue;

    @Column(name = "uncertainty_unit", nullable = false, length = 16)
    private String uncertaintyUnit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LosObservationJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getInsarProductId() { return insarProductId; }
    public void setInsarProductId(UUID insarProductId) { this.insarProductId = insarProductId; }
    public UUID getQualityAssessmentId() { return qualityAssessmentId; }
    public void setQualityAssessmentId(UUID qualityAssessmentId) { this.qualityAssessmentId = qualityAssessmentId; }
    public Geometry getLocationWgs84() { return locationWgs84; }
    public void setLocationWgs84(Geometry locationWgs84) { this.locationWgs84 = locationWgs84; }
    public BigDecimal getLosValue() { return losValue; }
    public void setLosValue(BigDecimal losValue) { this.losValue = losValue; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Instant getObservationStart() { return observationStart; }
    public void setObservationStart(Instant observationStart) { this.observationStart = observationStart; }
    public Instant getObservationEnd() { return observationEnd; }
    public void setObservationEnd(Instant observationEnd) { this.observationEnd = observationEnd; }
    public String getMeasurementComponent() { return measurementComponent; }
    public void setMeasurementComponent(String measurementComponent) { this.measurementComponent = measurementComponent; }
    public Map<String, Object> getAcquisitionGeometryJson() { return acquisitionGeometryJson; }
    public void setAcquisitionGeometryJson(Map<String, Object> acquisitionGeometryJson) { this.acquisitionGeometryJson = acquisitionGeometryJson; }
    public BigDecimal getUncertaintyValue() { return uncertaintyValue; }
    public void setUncertaintyValue(BigDecimal uncertaintyValue) { this.uncertaintyValue = uncertaintyValue; }
    public String getUncertaintyUnit() { return uncertaintyUnit; }
    public void setUncertaintyUnit(String uncertaintyUnit) { this.uncertaintyUnit = uncertaintyUnit; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
