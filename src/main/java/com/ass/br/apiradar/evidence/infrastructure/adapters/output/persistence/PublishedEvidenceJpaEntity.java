package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "published_evidences", schema = "radar")
public class PublishedEvidenceJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "evidence_origin", nullable = false, length = 48)
    private String evidenceOrigin;

    @Column(name = "bibliographic_reference", nullable = false, length = 300)
    private String bibliographicReference;

    @Column(name = "source_url", columnDefinition = "text", nullable = false)
    private String sourceUrl;

    @Column(name = "source_location", nullable = false, length = 255)
    private String sourceLocation;

    @Column(name = "spatial_scope_text", nullable = false, length = 255)
    private String spatialScopeText;

    @Column(name = "reported_point_or_area", nullable = false, length = 255)
    private String reportedPointOrArea;

    @Column(name = "sensor_platform", length = 200)
    private String sensorPlatform;

    @Column(name = "quantity_measured", nullable = false, length = 200)
    private String quantityMeasured;

    @Column(name = "measurement_direction", nullable = false, length = 120)
    private String measurementDirection;

    @Column(name = "reported_value_summary", columnDefinition = "text", nullable = false)
    private String reportedValueSummary;

    @Column(name = "unit", nullable = false, length = 48)
    private String unit;

    @Column(name = "observation_period", nullable = false, length = 160)
    private String observationPeriod;

    @Column(name = "sign_convention", columnDefinition = "text", nullable = false)
    private String signConvention;

    @Column(name = "spatial_reference", columnDefinition = "text", nullable = false)
    private String spatialReference;

    @Column(name = "spatial_reference_status", nullable = false, length = 48)
    private String spatialReferenceStatus;

    @Column(name = "observations_and_limitations", columnDefinition = "text", nullable = false)
    private String observationsAndLimitations;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private Instant registeredAt;

    @Column(name = "measurement_quantity_code", length = 48)
    private String measurementQuantityCode;

    @Column(name = "measurement_direction_code", length = 48)
    private String measurementDirectionCode;

    @Column(name = "unit_dimension_code", length = 48)
    private String unitDimensionCode;

    @Column(name = "period_start_iso", length = 32)
    private String periodStartIso;

    @Column(name = "period_end_iso", length = 32)
    private String periodEndIso;

    @Column(name = "period_granularity", length = 32)
    private String periodGranularity;

    @Column(name = "reported_area_code", length = 128)
    private String reportedAreaCode;

    @Column(name = "reported_area_type", length = 32)
    private String reportedAreaType;

    @Column(name = "reported_area_confirmation_status", nullable = false, length = 32)
    private String reportedAreaConfirmationStatus = "UNCONFIRMED";

    @Column(name = "measurement_reference_id", length = 128)
    private String measurementReferenceId;

    @Column(name = "sign_convention_status", nullable = false, length = 32)
    private String signConventionStatus = "UNCONFIRMED";

    @Column(name = "sign_convention_polarity", length = 48)
    private String signConventionPolarity;

    protected PublishedEvidenceJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getEvidenceOrigin() { return evidenceOrigin; }
    public void setEvidenceOrigin(String evidenceOrigin) { this.evidenceOrigin = evidenceOrigin; }
    public String getBibliographicReference() { return bibliographicReference; }
    public void setBibliographicReference(String bibliographicReference) { this.bibliographicReference = bibliographicReference; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getSourceLocation() { return sourceLocation; }
    public void setSourceLocation(String sourceLocation) { this.sourceLocation = sourceLocation; }
    public String getSpatialScopeText() { return spatialScopeText; }
    public void setSpatialScopeText(String spatialScopeText) { this.spatialScopeText = spatialScopeText; }
    public String getReportedPointOrArea() { return reportedPointOrArea; }
    public void setReportedPointOrArea(String reportedPointOrArea) { this.reportedPointOrArea = reportedPointOrArea; }
    public String getSensorPlatform() { return sensorPlatform; }
    public void setSensorPlatform(String sensorPlatform) { this.sensorPlatform = sensorPlatform; }
    public String getQuantityMeasured() { return quantityMeasured; }
    public void setQuantityMeasured(String quantityMeasured) { this.quantityMeasured = quantityMeasured; }
    public String getMeasurementDirection() { return measurementDirection; }
    public void setMeasurementDirection(String measurementDirection) { this.measurementDirection = measurementDirection; }
    public String getReportedValueSummary() { return reportedValueSummary; }
    public void setReportedValueSummary(String reportedValueSummary) { this.reportedValueSummary = reportedValueSummary; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getObservationPeriod() { return observationPeriod; }
    public void setObservationPeriod(String observationPeriod) { this.observationPeriod = observationPeriod; }
    public String getSignConvention() { return signConvention; }
    public void setSignConvention(String signConvention) { this.signConvention = signConvention; }
    public String getSpatialReference() { return spatialReference; }
    public void setSpatialReference(String spatialReference) { this.spatialReference = spatialReference; }
    public String getSpatialReferenceStatus() { return spatialReferenceStatus; }
    public void setSpatialReferenceStatus(String spatialReferenceStatus) { this.spatialReferenceStatus = spatialReferenceStatus; }
    public String getObservationsAndLimitations() { return observationsAndLimitations; }
    public void setObservationsAndLimitations(String observationsAndLimitations) { this.observationsAndLimitations = observationsAndLimitations; }
    public Instant getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(Instant registeredAt) { this.registeredAt = registeredAt; }
    public String getMeasurementQuantityCode() { return measurementQuantityCode; }
    public void setMeasurementQuantityCode(String measurementQuantityCode) { this.measurementQuantityCode = measurementQuantityCode; }
    public String getMeasurementDirectionCode() { return measurementDirectionCode; }
    public void setMeasurementDirectionCode(String measurementDirectionCode) { this.measurementDirectionCode = measurementDirectionCode; }
    public String getUnitDimensionCode() { return unitDimensionCode; }
    public void setUnitDimensionCode(String unitDimensionCode) { this.unitDimensionCode = unitDimensionCode; }
    public String getPeriodStartIso() { return periodStartIso; }
    public void setPeriodStartIso(String periodStartIso) { this.periodStartIso = periodStartIso; }
    public String getPeriodEndIso() { return periodEndIso; }
    public void setPeriodEndIso(String periodEndIso) { this.periodEndIso = periodEndIso; }
    public String getPeriodGranularity() { return periodGranularity; }
    public void setPeriodGranularity(String periodGranularity) { this.periodGranularity = periodGranularity; }
    public String getReportedAreaCode() { return reportedAreaCode; }
    public void setReportedAreaCode(String reportedAreaCode) { this.reportedAreaCode = reportedAreaCode; }
    public String getReportedAreaType() { return reportedAreaType; }
    public void setReportedAreaType(String reportedAreaType) { this.reportedAreaType = reportedAreaType; }
    public String getReportedAreaConfirmationStatus() { return reportedAreaConfirmationStatus; }
    public void setReportedAreaConfirmationStatus(String reportedAreaConfirmationStatus) { this.reportedAreaConfirmationStatus = reportedAreaConfirmationStatus; }
    public String getMeasurementReferenceId() { return measurementReferenceId; }
    public void setMeasurementReferenceId(String measurementReferenceId) { this.measurementReferenceId = measurementReferenceId; }
    public String getSignConventionStatus() { return signConventionStatus; }
    public void setSignConventionStatus(String signConventionStatus) { this.signConventionStatus = signConventionStatus; }
    public String getSignConventionPolarity() { return signConventionPolarity; }
    public void setSignConventionPolarity(String signConventionPolarity) { this.signConventionPolarity = signConventionPolarity; }
}
