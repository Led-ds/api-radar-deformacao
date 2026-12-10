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

@Entity
@Table(name = "processing_runs", schema = "radar")
public class ProcessingRunJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "aoi_id", nullable = false)
    private UUID aoiId;

    @Column(name = "insar_job_id", length = 160)
    private String insarJobId;

    @Column(name = "reference_scene_id", nullable = false)
    private UUID referenceSceneId;

    @Column(name = "secondary_scene_id", nullable = false)
    private UUID secondarySceneId;

    @Column(name = "reference_burst_id")
    private UUID referenceBurstId;

    @Column(name = "secondary_burst_id")
    private UUID secondaryBurstId;

    @Column(name = "modality", nullable = false, length = 32)
    private String modality;

    @Column(name = "pipeline_name", nullable = false, length = 80)
    private String pipelineName;

    @Column(name = "pipeline_version", nullable = false, length = 64)
    private String pipelineVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters_json", nullable = false)
    private Map<String, Object> parametersJson;

    @Column(name = "run_status", nullable = false, length = 32)
    private String runStatus;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "correlation_id", nullable = false, length = 128)
    private String correlationId;

    @Column(name = "failure_reason", columnDefinition = "text")
    private String failureReason;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProcessingRunJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAoiId() { return aoiId; }
    public void setAoiId(UUID aoiId) { this.aoiId = aoiId; }
    public String getInsarJobId() { return insarJobId; }
    public void setInsarJobId(String insarJobId) { this.insarJobId = insarJobId; }
    public UUID getReferenceSceneId() { return referenceSceneId; }
    public void setReferenceSceneId(UUID referenceSceneId) { this.referenceSceneId = referenceSceneId; }
    public UUID getSecondarySceneId() { return secondarySceneId; }
    public void setSecondarySceneId(UUID secondarySceneId) { this.secondarySceneId = secondarySceneId; }
    public UUID getReferenceBurstId() { return referenceBurstId; }
    public void setReferenceBurstId(UUID referenceBurstId) { this.referenceBurstId = referenceBurstId; }
    public UUID getSecondaryBurstId() { return secondaryBurstId; }
    public void setSecondaryBurstId(UUID secondaryBurstId) { this.secondaryBurstId = secondaryBurstId; }
    public String getModality() { return modality; }
    public void setModality(String modality) { this.modality = modality; }
    public String getPipelineName() { return pipelineName; }
    public void setPipelineName(String pipelineName) { this.pipelineName = pipelineName; }
    public String getPipelineVersion() { return pipelineVersion; }
    public void setPipelineVersion(String pipelineVersion) { this.pipelineVersion = pipelineVersion; }
    public Map<String, Object> getParametersJson() { return parametersJson; }
    public void setParametersJson(Map<String, Object> parametersJson) { this.parametersJson = parametersJson; }
    public String getRunStatus() { return runStatus; }
    public void setRunStatus(String runStatus) { this.runStatus = runStatus; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
