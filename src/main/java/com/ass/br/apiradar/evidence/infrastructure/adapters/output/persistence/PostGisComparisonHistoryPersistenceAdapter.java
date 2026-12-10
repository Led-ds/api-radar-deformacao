package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import com.ass.br.apiradar.evidence.domain.model.ComparisonClassification;
import com.ass.br.apiradar.evidence.domain.model.ComparisonReason;
import com.ass.br.apiradar.evidence.domain.model.ComparisonReasonCategory;
import com.ass.br.apiradar.evidence.domain.model.ComparisonReasonCode;
import com.ass.br.apiradar.evidence.domain.model.EvaluatedComparisonCriteria;
import com.ass.br.apiradar.evidence.domain.model.EvidenceOrigin;
import com.ass.br.apiradar.evidence.domain.model.MeasurementDirectionCode;
import com.ass.br.apiradar.evidence.domain.model.MeasurementQuantityCode;
import com.ass.br.apiradar.evidence.domain.model.MetadataConfirmationStatus;
import com.ass.br.apiradar.evidence.domain.model.PeriodGranularity;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAssessment;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonMetadata;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;
import com.ass.br.apiradar.evidence.domain.model.ReportedAreaType;
import com.ass.br.apiradar.evidence.domain.model.SignConventionPolarity;
import com.ass.br.apiradar.evidence.domain.model.SignConventionStatus;
import com.ass.br.apiradar.evidence.domain.model.SpatialReferenceStatus;
import com.ass.br.apiradar.evidence.domain.model.UnitDimensionCode;
import com.ass.br.apiradar.evidence.domain.ports.output.PublishedEvidenceComparisonHistoryPort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA/PostGIS para persistência e reconstrução imutável do histórico de comparações.
 */
@Component
public class PostGisComparisonHistoryPersistenceAdapter implements PublishedEvidenceComparisonHistoryPort {

    private final PublishedEvidenceComparisonAnalysisJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    public PostGisComparisonHistoryPersistenceAdapter(
            PublishedEvidenceComparisonAnalysisJpaRepository jpaRepository,
            ObjectMapper objectMapper
    ) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public PublishedEvidenceComparisonAnalysis save(PublishedEvidenceComparisonAnalysis analysis) {
        PublishedEvidenceComparisonAnalysisJpaEntity entity = toEntity(analysis);
        PublishedEvidenceComparisonAnalysisJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedEvidenceComparisonAnalysis> findByIdAndOrganizationId(UUID id, UUID organizationId) {
        return jpaRepository.findByIdAndOrganizationId(id, organizationId).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedEvidenceComparisonAnalysis> findByOrganizationIdAndExecutionKey(
            UUID organizationId,
            String evaluationExecutionKey
    ) {
        return jpaRepository.findByOrganizationIdAndEvaluationExecutionKey(organizationId, evaluationExecutionKey)
                .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublishedEvidenceComparisonAnalysis> findAllByOrganizationIdOrderedByRecent(UUID organizationId) {
        return jpaRepository.findAllByOrganizationIdOrderByAnalyzedAtDescCreatedAtDesc(organizationId).stream()
                .map(this::toDomain)
                .toList();
    }

    private PublishedEvidenceComparisonAnalysisJpaEntity toEntity(PublishedEvidenceComparisonAnalysis domain) {
        PublishedEvidenceComparisonAnalysisJpaEntity entity = new PublishedEvidenceComparisonAnalysisJpaEntity();
        entity.setId(domain.id());
        entity.setOrganizationId(domain.organizationId());
        entity.setAnalyzedAt(domain.analyzedAt());
        entity.setCreatedAt(domain.createdAt());
        entity.setTitle(domain.title());
        entity.setRegionSummary(domain.regionSummary());
        entity.setLeftEvidenceId(domain.leftEvidenceId());
        entity.setRightEvidenceId(domain.rightEvidenceId());
        entity.setLeftBibliographicReference(domain.leftBibliographicReference());
        entity.setRightBibliographicReference(domain.rightBibliographicReference());
        entity.setClassification(domain.classification().name());
        entity.setRuleVersion(domain.ruleVersion());
        entity.setAssessmentFingerprint(domain.assessmentFingerprint());
        entity.setEvaluationExecutionKey(domain.evaluationExecutionKey());
        entity.setPreviousAnalysisId(domain.previousAnalysisId());

        SnapshotPayload snapshot = SnapshotPayload.fromDomain(domain);
        Map<String, Object> payloadMap = objectMapper.convertValue(snapshot, new TypeReference<>() {});
        entity.setSnapshotPayload(payloadMap);
        return entity;
    }

    private PublishedEvidenceComparisonAnalysis toDomain(PublishedEvidenceComparisonAnalysisJpaEntity entity) {
        SnapshotPayload snapshot = objectMapper.convertValue(entity.getSnapshotPayload(), SnapshotPayload.class);
        PublishedEvidenceComparisonAssessment assessment = snapshot.toAssessmentDomain();
        return new PublishedEvidenceComparisonAnalysis(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getAnalyzedAt(),
                entity.getCreatedAt(),
                entity.getTitle(),
                entity.getRegionSummary(),
                entity.getLeftEvidenceId(),
                entity.getRightEvidenceId(),
                entity.getLeftBibliographicReference(),
                entity.getRightBibliographicReference(),
                ComparisonClassification.valueOf(entity.getClassification()),
                entity.getRuleVersion(),
                entity.getAssessmentFingerprint(),
                entity.getEvaluationExecutionKey(),
                entity.getPreviousAnalysisId(),
                assessment,
                snapshot.methodologicalGuardrails()
        );
    }

    private record SnapshotPayload(
            String originGroup,
            String ruleVersion,
            String assessmentFingerprint,
            String classification,
            List<ReasonSnapshot> reasons,
            CriteriaSnapshot evaluatedCriteria,
            EvidenceSnapshot leftEvidence,
            EvidenceSnapshot rightEvidence,
            List<String> methodologicalGuardrails
    ) {
        static SnapshotPayload fromDomain(PublishedEvidenceComparisonAnalysis domain) {
            PublishedEvidenceComparisonAssessment a = domain.assessmentSnapshot();
            return new SnapshotPayload(
                    EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE.name(),
                    a.ruleVersion(),
                    a.assessmentFingerprint(),
                    a.classification().name(),
                    a.reasons().stream()
                            .map(r -> new ReasonSnapshot(r.code().name(), r.category().name(), r.message()))
                            .toList(),
                    CriteriaSnapshot.fromDomain(a.evaluatedCriteria()),
                    EvidenceSnapshot.fromDomain(a.leftEvidence()),
                    EvidenceSnapshot.fromDomain(a.rightEvidence()),
                    domain.methodologicalGuardrails()
            );
        }

        PublishedEvidenceComparisonAssessment toAssessmentDomain() {
            return new PublishedEvidenceComparisonAssessment(
                    ruleVersion,
                    assessmentFingerprint,
                    ComparisonClassification.valueOf(classification),
                    reasons == null ? List.of() : reasons.stream()
                            .map(r -> new ComparisonReason(
                                    ComparisonReasonCode.valueOf(r.code()),
                                    ComparisonReasonCategory.valueOf(r.category()),
                                    r.message()
                            ))
                            .toList(),
                    leftEvidence.toDomain(),
                    rightEvidence.toDomain(),
                    evaluatedCriteria.toDomain()
            );
        }
    }

    private record ReasonSnapshot(String code, String category, String message) {
    }

    private record CriteriaSnapshot(
            String measurementQuantity,
            String measurementDirection,
            String unitDimension,
            String observationPeriod,
            String reportedArea,
            String measurementReference,
            String signConvention
    ) {
        static CriteriaSnapshot fromDomain(EvaluatedComparisonCriteria c) {
            return new CriteriaSnapshot(
                    c.measurementQuantity(),
                    c.measurementDirection(),
                    c.unitDimension(),
                    c.observationPeriod(),
                    c.reportedArea(),
                    c.measurementReference(),
                    c.signConvention()
            );
        }

        EvaluatedComparisonCriteria toDomain() {
            return new EvaluatedComparisonCriteria(
                    measurementQuantity,
                    measurementDirection,
                    unitDimension,
                    observationPeriod,
                    reportedArea,
                    measurementReference,
                    signConvention
            );
        }
    }

    private record ObservationSnapshot(
            String id,
            int displayOrder,
            String valueText,
            String unit,
            String periodText,
            String notes
    ) {
        static ObservationSnapshot fromDomain(PublishedEvidenceObservation o) {
            return new ObservationSnapshot(
                    o.id().toString(),
                    o.displayOrder(),
                    o.valueText(),
                    o.unit(),
                    o.periodText(),
                    o.notes()
            );
        }

        PublishedEvidenceObservation toDomain() {
            return new PublishedEvidenceObservation(
                    UUID.fromString(id),
                    displayOrder,
                    valueText,
                    unit,
                    periodText,
                    notes
            );
        }
    }

    private record MetadataSnapshot(
            String measurementQuantityCode,
            String measurementDirectionCode,
            String unitDimensionCode,
            String periodStartIso,
            String periodEndIso,
            String periodGranularity,
            String reportedAreaCode,
            String reportedAreaType,
            String reportedAreaConfirmationStatus,
            String measurementReferenceId,
            String signConventionStatus,
            String signConventionPolarity
    ) {
        static MetadataSnapshot fromDomain(PublishedEvidenceComparisonMetadata m) {
            return new MetadataSnapshot(
                    m.measurementQuantityCode() != null ? m.measurementQuantityCode().name() : null,
                    m.measurementDirectionCode() != null ? m.measurementDirectionCode().name() : null,
                    m.unitDimensionCode() != null ? m.unitDimensionCode().name() : null,
                    m.periodStartIso(),
                    m.periodEndIso(),
                    m.periodGranularity() != null ? m.periodGranularity().name() : null,
                    m.reportedAreaCode(),
                    m.reportedAreaType() != null ? m.reportedAreaType().name() : null,
                    m.reportedAreaConfirmationStatus().name(),
                    m.measurementReferenceId(),
                    m.signConventionStatus().name(),
                    m.signConventionPolarity() != null ? m.signConventionPolarity().name() : null
            );
        }

        PublishedEvidenceComparisonMetadata toDomain() {
            return new PublishedEvidenceComparisonMetadata(
                    measurementQuantityCode != null ? MeasurementQuantityCode.valueOf(measurementQuantityCode) : null,
                    measurementDirectionCode != null ? MeasurementDirectionCode.valueOf(measurementDirectionCode) : null,
                    unitDimensionCode != null ? UnitDimensionCode.valueOf(unitDimensionCode) : null,
                    periodStartIso,
                    periodEndIso,
                    periodGranularity != null ? PeriodGranularity.valueOf(periodGranularity) : null,
                    reportedAreaCode,
                    reportedAreaType != null ? ReportedAreaType.valueOf(reportedAreaType) : null,
                    reportedAreaConfirmationStatus != null
                            ? MetadataConfirmationStatus.valueOf(reportedAreaConfirmationStatus)
                            : MetadataConfirmationStatus.UNCONFIRMED,
                    measurementReferenceId,
                    signConventionStatus != null
                            ? SignConventionStatus.valueOf(signConventionStatus)
                            : SignConventionStatus.UNCONFIRMED,
                    signConventionPolarity != null ? SignConventionPolarity.valueOf(signConventionPolarity) : null
            );
        }
    }

    private record EvidenceSnapshot(
            String id,
            String evidenceOrigin,
            String bibliographicReference,
            String sourceUrl,
            String sourceLocation,
            String spatialScopeText,
            String reportedPointOrArea,
            String sensorPlatform,
            String quantityMeasured,
            String measurementDirection,
            String reportedValueSummary,
            String unit,
            String observationPeriod,
            String signConvention,
            String spatialReference,
            String spatialReferenceStatus,
            String observationsAndLimitations,
            String registeredAt,
            List<ObservationSnapshot> observations,
            MetadataSnapshot comparisonMetadata
    ) {
        static EvidenceSnapshot fromDomain(PublishedEvidence e) {
            return new EvidenceSnapshot(
                    e.id().toString(),
                    e.evidenceOrigin().name(),
                    e.bibliographicReference(),
                    e.sourceUrl(),
                    e.sourceLocation(),
                    e.spatialScopeText(),
                    e.reportedPointOrArea(),
                    e.sensorPlatform(),
                    e.quantityMeasured(),
                    e.measurementDirection(),
                    e.reportedValueSummary(),
                    e.unit(),
                    e.observationPeriod(),
                    e.signConvention(),
                    e.spatialReference(),
                    e.spatialReferenceStatus().name(),
                    e.observationsAndLimitations(),
                    e.registeredAt().toString(),
                    e.observations().stream().map(ObservationSnapshot::fromDomain).toList(),
                    MetadataSnapshot.fromDomain(e.comparisonMetadata())
            );
        }

        PublishedEvidence toDomain() {
            return new PublishedEvidence(
                    UUID.fromString(id),
                    EvidenceOrigin.valueOf(evidenceOrigin),
                    bibliographicReference,
                    sourceUrl,
                    sourceLocation,
                    spatialScopeText,
                    reportedPointOrArea,
                    sensorPlatform,
                    quantityMeasured,
                    measurementDirection,
                    reportedValueSummary,
                    unit,
                    observationPeriod,
                    signConvention,
                    spatialReference,
                    SpatialReferenceStatus.valueOf(spatialReferenceStatus),
                    observationsAndLimitations,
                    Instant.parse(registeredAt),
                    observations.stream().map(ObservationSnapshot::toDomain).toList(),
                    comparisonMetadata != null
                            ? comparisonMetadata.toDomain()
                            : PublishedEvidenceComparisonMetadata.unstructured()
            );
        }
    }
}
