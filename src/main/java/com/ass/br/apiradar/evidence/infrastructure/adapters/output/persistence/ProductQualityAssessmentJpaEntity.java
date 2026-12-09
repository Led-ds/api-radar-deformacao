package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "product_quality_assessments", schema = "radar")
public class ProductQualityAssessmentJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "insar_product_id", nullable = false)
    private UUID insarProductId;

    @Column(name = "coherence_min", nullable = false, precision = 6, scale = 4)
    private BigDecimal coherenceMin;

    @Column(name = "coherence_max", nullable = false, precision = 6, scale = 4)
    private BigDecimal coherenceMax;

    @Column(name = "coherence_mean", nullable = false, precision = 6, scale = 4)
    private BigDecimal coherenceMean;

    @Column(name = "valid_pixels", nullable = false)
    private Long validPixels;

    @Column(name = "total_pixels", nullable = false)
    private Long totalPixels;

    @Column(name = "aoi_coverage_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal aoiCoveragePct;

    @Column(name = "phase_integrity_valid", nullable = false)
    private Boolean phaseIntegrityValid;

    @Column(name = "qa_verdict", nullable = false, length = 32)
    private String qaVerdict;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "warnings_json", nullable = false)
    private List<String> warningsJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "limitations_json", nullable = false)
    private List<String> limitationsJson;

    @Column(name = "rule_version", nullable = false, length = 64)
    private String ruleVersion;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    protected ProductQualityAssessmentJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getInsarProductId() { return insarProductId; }
    public void setInsarProductId(UUID insarProductId) { this.insarProductId = insarProductId; }
    public BigDecimal getCoherenceMin() { return coherenceMin; }
    public void setCoherenceMin(BigDecimal coherenceMin) { this.coherenceMin = coherenceMin; }
    public BigDecimal getCoherenceMax() { return coherenceMax; }
    public void setCoherenceMax(BigDecimal coherenceMax) { this.coherenceMax = coherenceMax; }
    public BigDecimal getCoherenceMean() { return coherenceMean; }
    public void setCoherenceMean(BigDecimal coherenceMean) { this.coherenceMean = coherenceMean; }
    public Long getValidPixels() { return validPixels; }
    public void setValidPixels(Long validPixels) { this.validPixels = validPixels; }
    public Long getTotalPixels() { return totalPixels; }
    public void setTotalPixels(Long totalPixels) { this.totalPixels = totalPixels; }
    public BigDecimal getAoiCoveragePct() { return aoiCoveragePct; }
    public void setAoiCoveragePct(BigDecimal aoiCoveragePct) { this.aoiCoveragePct = aoiCoveragePct; }
    public Boolean getPhaseIntegrityValid() { return phaseIntegrityValid; }
    public void setPhaseIntegrityValid(Boolean phaseIntegrityValid) { this.phaseIntegrityValid = phaseIntegrityValid; }
    public String getQaVerdict() { return qaVerdict; }
    public void setQaVerdict(String qaVerdict) { this.qaVerdict = qaVerdict; }
    public List<String> getWarningsJson() { return warningsJson; }
    public void setWarningsJson(List<String> warningsJson) { this.warningsJson = warningsJson; }
    public List<String> getLimitationsJson() { return limitationsJson; }
    public void setLimitationsJson(List<String> limitationsJson) { this.limitationsJson = limitationsJson; }
    public String getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(String ruleVersion) { this.ruleVersion = ruleVersion; }
    public Instant getAssessedAt() { return assessedAt; }
    public void setAssessedAt(Instant assessedAt) { this.assessedAt = assessedAt; }
}
