package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Entidade JPA mapeada para radar.published_evidence_comparison_analyses (V7).
 * Todas as colunas são imutáveis após inserção; nunca armazena binário PDF.
 */
@Entity
@Table(name = "published_evidence_comparison_analyses", schema = "radar")
public class PublishedEvidenceComparisonAnalysisJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Column(name = "analyzed_at", nullable = false, updatable = false)
    private Instant analyzedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "title", nullable = false, updatable = false, length = 255)
    private String title;

    @Column(name = "region_summary", nullable = false, updatable = false, columnDefinition = "text")
    private String regionSummary;

    @Column(name = "left_evidence_id", nullable = false, updatable = false)
    private UUID leftEvidenceId;

    @Column(name = "right_evidence_id", nullable = false, updatable = false)
    private UUID rightEvidenceId;

    @Column(name = "left_bibliographic_reference", nullable = false, updatable = false, length = 300)
    private String leftBibliographicReference;

    @Column(name = "right_bibliographic_reference", nullable = false, updatable = false, length = 300)
    private String rightBibliographicReference;

    @Column(name = "classification", nullable = false, updatable = false, length = 64)
    private String classification;

    @Column(name = "rule_version", nullable = false, updatable = false, length = 80)
    private String ruleVersion;

    @Column(name = "assessment_fingerprint", nullable = false, updatable = false, length = 64)
    private String assessmentFingerprint;

    @Column(name = "evaluation_execution_key", nullable = false, updatable = false, length = 128)
    private String evaluationExecutionKey;

    @Column(name = "previous_analysis_id", updatable = false)
    private UUID previousAnalysisId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot_payload", nullable = false, updatable = false)
    private Map<String, Object> snapshotPayload;

    protected PublishedEvidenceComparisonAnalysisJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }

    public Instant getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Instant analyzedAt) { this.analyzedAt = analyzedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getRegionSummary() { return regionSummary; }
    public void setRegionSummary(String regionSummary) { this.regionSummary = regionSummary; }

    public UUID getLeftEvidenceId() { return leftEvidenceId; }
    public void setLeftEvidenceId(UUID leftEvidenceId) { this.leftEvidenceId = leftEvidenceId; }

    public UUID getRightEvidenceId() { return rightEvidenceId; }
    public void setRightEvidenceId(UUID rightEvidenceId) { this.rightEvidenceId = rightEvidenceId; }

    public String getLeftBibliographicReference() { return leftBibliographicReference; }
    public void setLeftBibliographicReference(String leftBibliographicReference) {
        this.leftBibliographicReference = leftBibliographicReference;
    }

    public String getRightBibliographicReference() { return rightBibliographicReference; }
    public void setRightBibliographicReference(String rightBibliographicReference) {
        this.rightBibliographicReference = rightBibliographicReference;
    }

    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }

    public String getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(String ruleVersion) { this.ruleVersion = ruleVersion; }

    public String getAssessmentFingerprint() { return assessmentFingerprint; }
    public void setAssessmentFingerprint(String assessmentFingerprint) {
        this.assessmentFingerprint = assessmentFingerprint;
    }

    public String getEvaluationExecutionKey() { return evaluationExecutionKey; }
    public void setEvaluationExecutionKey(String evaluationExecutionKey) {
        this.evaluationExecutionKey = evaluationExecutionKey;
    }

    public UUID getPreviousAnalysisId() { return previousAnalysisId; }
    public void setPreviousAnalysisId(UUID previousAnalysisId) { this.previousAnalysisId = previousAnalysisId; }

    public Map<String, Object> getSnapshotPayload() { return snapshotPayload; }
    public void setSnapshotPayload(Map<String, Object> snapshotPayload) { this.snapshotPayload = snapshotPayload; }
}
