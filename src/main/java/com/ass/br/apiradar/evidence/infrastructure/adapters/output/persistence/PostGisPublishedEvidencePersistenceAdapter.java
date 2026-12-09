package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import com.ass.br.apiradar.evidence.domain.model.EvidenceOrigin;
import com.ass.br.apiradar.evidence.domain.model.MeasurementDirectionCode;
import com.ass.br.apiradar.evidence.domain.model.MeasurementQuantityCode;
import com.ass.br.apiradar.evidence.domain.model.MetadataConfirmationStatus;
import com.ass.br.apiradar.evidence.domain.model.PeriodGranularity;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonMetadata;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;
import com.ass.br.apiradar.evidence.domain.model.ReportedAreaType;
import com.ass.br.apiradar.evidence.domain.model.SignConventionPolarity;
import com.ass.br.apiradar.evidence.domain.model.SignConventionStatus;
import com.ass.br.apiradar.evidence.domain.model.SpatialReferenceStatus;
import com.ass.br.apiradar.evidence.domain.model.UnitDimensionCode;
import com.ass.br.apiradar.evidence.domain.ports.output.PublishedEvidenceRepositoryPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA/PostGIS para persistência independente de evidências publicadas externas (Grupo A).
 */
@Component
public class PostGisPublishedEvidencePersistenceAdapter implements PublishedEvidenceRepositoryPort {

    private final PublishedEvidenceJpaRepository evidenceRepository;
    private final PublishedEvidenceObservationJpaRepository observationRepository;

    public PostGisPublishedEvidencePersistenceAdapter(
            PublishedEvidenceJpaRepository evidenceRepository,
            PublishedEvidenceObservationJpaRepository observationRepository
    ) {
        this.evidenceRepository = evidenceRepository;
        this.observationRepository = observationRepository;
    }

    @Override
    @Transactional
    public PublishedEvidence save(PublishedEvidence evidence) {
        PublishedEvidenceJpaEntity savedEvidence = evidenceRepository.saveAndFlush(toEntity(evidence));
        List<PublishedEvidenceObservationJpaEntity> obsEntities = evidence.observations().stream()
                .map(obs -> toObservationEntity(savedEvidence.getId(), obs))
                .toList();
        List<PublishedEvidenceObservationJpaEntity> savedObs = observationRepository.saveAllAndFlush(obsEntities);
        return toDomain(savedEvidence, savedObs);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublishedEvidence> findAllOrderedByRegistration() {
        List<PublishedEvidenceJpaEntity> evidences = evidenceRepository.findAllByOrderByRegisteredAtAsc();
        return assembleList(evidences);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedEvidence> findById(UUID id) {
        return evidenceRepository.findById(id).map(entity -> {
            List<PublishedEvidenceObservationJpaEntity> obs =
                    observationRepository.findByPublishedEvidenceIdOrderByDisplayOrderAsc(entity.getId());
            return toDomain(entity, obs);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublishedEvidence> findAllByIdsInOrder(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<PublishedEvidenceJpaEntity> found = evidenceRepository.findAllById(ids);
        List<PublishedEvidence> assembled = assembleList(found);
        Map<UUID, PublishedEvidence> byId = new LinkedHashMap<>();
        for (PublishedEvidence item : assembled) {
            byId.put(item.id(), item);
        }
        List<PublishedEvidence> ordered = new ArrayList<>();
        for (UUID id : ids) {
            PublishedEvidence item = byId.get(id);
            if (item != null) {
                ordered.add(item);
            }
        }
        return ordered;
    }

    private List<PublishedEvidence> assembleList(List<PublishedEvidenceJpaEntity> evidences) {
        if (evidences.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = evidences.stream().map(PublishedEvidenceJpaEntity::getId).toList();
        List<PublishedEvidenceObservationJpaEntity> allObs = observationRepository
                .findByPublishedEvidenceIdInOrderByPublishedEvidenceIdAscDisplayOrderAsc(ids);

        Map<UUID, List<PublishedEvidenceObservationJpaEntity>> obsByEvidenceId = new LinkedHashMap<>();
        for (PublishedEvidenceObservationJpaEntity obs : allObs) {
            obsByEvidenceId.computeIfAbsent(obs.getPublishedEvidenceId(), ignored -> new ArrayList<>()).add(obs);
        }

        List<PublishedEvidence> result = new ArrayList<>(evidences.size());
        for (PublishedEvidenceJpaEntity entity : evidences) {
            List<PublishedEvidenceObservationJpaEntity> obs =
                    obsByEvidenceId.getOrDefault(entity.getId(), List.of());
            result.add(toDomain(entity, obs));
        }
        return result;
    }

    private PublishedEvidenceJpaEntity toEntity(PublishedEvidence e) {
        PublishedEvidenceJpaEntity entity = new PublishedEvidenceJpaEntity();
        entity.setId(e.id());
        entity.setEvidenceOrigin(e.evidenceOrigin().name());
        entity.setBibliographicReference(e.bibliographicReference());
        entity.setSourceUrl(e.sourceUrl());
        entity.setSourceLocation(e.sourceLocation());
        entity.setSpatialScopeText(e.spatialScopeText());
        entity.setReportedPointOrArea(e.reportedPointOrArea());
        entity.setSensorPlatform(e.sensorPlatform());
        entity.setQuantityMeasured(e.quantityMeasured());
        entity.setMeasurementDirection(e.measurementDirection());
        entity.setReportedValueSummary(e.reportedValueSummary());
        entity.setUnit(e.unit());
        entity.setObservationPeriod(e.observationPeriod());
        entity.setSignConvention(e.signConvention());
        entity.setSpatialReference(e.spatialReference());
        entity.setSpatialReferenceStatus(e.spatialReferenceStatus().name());
        entity.setObservationsAndLimitations(e.observationsAndLimitations());
        entity.setRegisteredAt(e.registeredAt());
        PublishedEvidenceComparisonMetadata meta = e.comparisonMetadata();
        entity.setMeasurementQuantityCode(meta.measurementQuantityCode() != null ? meta.measurementQuantityCode().name() : null);
        entity.setMeasurementDirectionCode(meta.measurementDirectionCode() != null ? meta.measurementDirectionCode().name() : null);
        entity.setUnitDimensionCode(meta.unitDimensionCode() != null ? meta.unitDimensionCode().name() : null);
        entity.setPeriodStartIso(meta.periodStartIso());
        entity.setPeriodEndIso(meta.periodEndIso());
        entity.setPeriodGranularity(meta.periodGranularity() != null ? meta.periodGranularity().name() : null);
        entity.setReportedAreaCode(meta.reportedAreaCode());
        entity.setReportedAreaType(meta.reportedAreaType() != null ? meta.reportedAreaType().name() : null);
        entity.setReportedAreaConfirmationStatus(meta.reportedAreaConfirmationStatus().name());
        entity.setMeasurementReferenceId(meta.measurementReferenceId());
        entity.setSignConventionStatus(meta.signConventionStatus().name());
        entity.setSignConventionPolarity(meta.signConventionPolarity() != null ? meta.signConventionPolarity().name() : null);
        return entity;
    }

    private PublishedEvidenceObservationJpaEntity toObservationEntity(UUID evidenceId, PublishedEvidenceObservation o) {
        PublishedEvidenceObservationJpaEntity entity = new PublishedEvidenceObservationJpaEntity();
        entity.setId(o.id());
        entity.setPublishedEvidenceId(evidenceId);
        entity.setDisplayOrder(o.displayOrder());
        entity.setValueText(o.valueText());
        entity.setUnit(o.unit());
        entity.setPeriodText(o.periodText());
        entity.setNotes(o.notes());
        return entity;
    }

    private PublishedEvidence toDomain(
            PublishedEvidenceJpaEntity e,
            List<PublishedEvidenceObservationJpaEntity> obsEntities
    ) {
        List<PublishedEvidenceObservation> observations = obsEntities.stream()
                .map(o -> new PublishedEvidenceObservation(
                        o.getId(),
                        o.getDisplayOrder(),
                        o.getValueText(),
                        o.getUnit(),
                        o.getPeriodText(),
                        o.getNotes()
                ))
                .toList();

        PublishedEvidenceComparisonMetadata metadata = new PublishedEvidenceComparisonMetadata(
                e.getMeasurementQuantityCode() != null ? MeasurementQuantityCode.valueOf(e.getMeasurementQuantityCode()) : null,
                e.getMeasurementDirectionCode() != null ? MeasurementDirectionCode.valueOf(e.getMeasurementDirectionCode()) : null,
                e.getUnitDimensionCode() != null ? UnitDimensionCode.valueOf(e.getUnitDimensionCode()) : null,
                e.getPeriodStartIso(),
                e.getPeriodEndIso(),
                e.getPeriodGranularity() != null ? PeriodGranularity.valueOf(e.getPeriodGranularity()) : null,
                e.getReportedAreaCode(),
                e.getReportedAreaType() != null ? ReportedAreaType.valueOf(e.getReportedAreaType()) : null,
                e.getReportedAreaConfirmationStatus() != null
                        ? MetadataConfirmationStatus.valueOf(e.getReportedAreaConfirmationStatus())
                        : MetadataConfirmationStatus.UNCONFIRMED,
                e.getMeasurementReferenceId(),
                e.getSignConventionStatus() != null
                        ? SignConventionStatus.valueOf(e.getSignConventionStatus())
                        : SignConventionStatus.UNCONFIRMED,
                e.getSignConventionPolarity() != null ? SignConventionPolarity.valueOf(e.getSignConventionPolarity()) : null
        );

        return new PublishedEvidence(
                e.getId(),
                EvidenceOrigin.valueOf(e.getEvidenceOrigin()),
                e.getBibliographicReference(),
                e.getSourceUrl(),
                e.getSourceLocation(),
                e.getSpatialScopeText(),
                e.getReportedPointOrArea(),
                e.getSensorPlatform(),
                e.getQuantityMeasured(),
                e.getMeasurementDirection(),
                e.getReportedValueSummary(),
                e.getUnit(),
                e.getObservationPeriod(),
                e.getSignConvention(),
                e.getSpatialReference(),
                SpatialReferenceStatus.valueOf(e.getSpatialReferenceStatus()),
                e.getObservationsAndLimitations(),
                e.getRegisteredAt(),
                observations,
                metadata
        );
    }
}
