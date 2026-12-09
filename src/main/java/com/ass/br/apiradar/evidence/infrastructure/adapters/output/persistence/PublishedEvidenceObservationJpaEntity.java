package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "published_evidence_observations", schema = "radar")
public class PublishedEvidenceObservationJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "published_evidence_id", nullable = false)
    private UUID publishedEvidenceId;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(name = "value_text", nullable = false, length = 160)
    private String valueText;

    @Column(name = "unit", nullable = false, length = 48)
    private String unit;

    @Column(name = "period_text", nullable = false, length = 160)
    private String periodText;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    protected PublishedEvidenceObservationJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPublishedEvidenceId() { return publishedEvidenceId; }
    public void setPublishedEvidenceId(UUID publishedEvidenceId) { this.publishedEvidenceId = publishedEvidenceId; }
    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
    public String getValueText() { return valueText; }
    public void setValueText(String valueText) { this.valueText = valueText; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getPeriodText() { return periodText; }
    public void setPeriodText(String periodText) { this.periodText = periodText; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
