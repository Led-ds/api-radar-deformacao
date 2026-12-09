package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "technical_interpretations", schema = "radar")
public class TechnicalInterpretationJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "los_observation_id", nullable = false)
    private UUID losObservationId;

    @Column(name = "insar_product_id", nullable = false)
    private UUID insarProductId;

    @Column(name = "quality_assessment_id", nullable = false)
    private UUID qualityAssessmentId;

    @Column(name = "conclusion_text", columnDefinition = "text", nullable = false)
    private String conclusionText;

    @Column(name = "caveats_text", columnDefinition = "text", nullable = false)
    private String caveatsText;

    @Column(name = "author_name", nullable = false, length = 160)
    private String authorName;

    @Column(name = "author_role", length = 100)
    private String authorRole;

    @Column(name = "interpretation_version", nullable = false)
    private Integer interpretationVersion;

    @Column(name = "review_status", nullable = false, length = 32)
    private String reviewStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TechnicalInterpretationJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getLosObservationId() { return losObservationId; }
    public void setLosObservationId(UUID losObservationId) { this.losObservationId = losObservationId; }
    public UUID getInsarProductId() { return insarProductId; }
    public void setInsarProductId(UUID insarProductId) { this.insarProductId = insarProductId; }
    public UUID getQualityAssessmentId() { return qualityAssessmentId; }
    public void setQualityAssessmentId(UUID qualityAssessmentId) { this.qualityAssessmentId = qualityAssessmentId; }
    public String getConclusionText() { return conclusionText; }
    public void setConclusionText(String conclusionText) { this.conclusionText = conclusionText; }
    public String getCaveatsText() { return caveatsText; }
    public void setCaveatsText(String caveatsText) { this.caveatsText = caveatsText; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getAuthorRole() { return authorRole; }
    public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }
    public Integer getInterpretationVersion() { return interpretationVersion; }
    public void setInterpretationVersion(Integer interpretationVersion) { this.interpretationVersion = interpretationVersion; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
