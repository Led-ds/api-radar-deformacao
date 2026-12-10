package com.ass.br.apiradar.evidence.infrastructure.adapters.output.persistence;

import com.ass.br.apiradar.evidence.domain.model.*;
import com.ass.br.apiradar.evidence.domain.ports.output.ScientificEvidenceRepositoryPort;
import com.ass.br.apiradar.shared.domain.model.AoiId;
import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de persistência PostGIS/JPA para toda a cadeia de evidências científicas InSAR.
 */
@Component
public class PostGisScientificEvidencePersistenceAdapter implements ScientificEvidenceRepositoryPort {

    private final SarSceneJpaRepository sceneRepository;
    private final SarBurstJpaRepository burstRepository;
    private final ProcessingRunJpaRepository runRepository;
    private final InSarProductJpaRepository productRepository;
    private final ProductArtifactJpaRepository artifactRepository;
    private final ProductQualityAssessmentJpaRepository qualityRepository;
    private final LosObservationJpaRepository losRepository;
    private final TechnicalInterpretationJpaRepository interpretationRepository;

    public PostGisScientificEvidencePersistenceAdapter(
            SarSceneJpaRepository sceneRepository,
            SarBurstJpaRepository burstRepository,
            ProcessingRunJpaRepository runRepository,
            InSarProductJpaRepository productRepository,
            ProductArtifactJpaRepository artifactRepository,
            ProductQualityAssessmentJpaRepository qualityRepository,
            LosObservationJpaRepository losRepository,
            TechnicalInterpretationJpaRepository interpretationRepository
    ) {
        this.sceneRepository = sceneRepository;
        this.burstRepository = burstRepository;
        this.runRepository = runRepository;
        this.productRepository = productRepository;
        this.artifactRepository = artifactRepository;
        this.qualityRepository = qualityRepository;
        this.losRepository = losRepository;
        this.interpretationRepository = interpretationRepository;
    }

    @Override
    @Transactional
    public SarSceneEvidence saveScene(SarSceneEvidence scene) {
        return toDomain(sceneRepository.saveAndFlush(toEntity(scene)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SarSceneEvidence> findSceneById(UUID id) {
        return sceneRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SarSceneEvidence> findSceneByProviderAndExternalId(String provider, String externalSceneId) {
        return sceneRepository.findByProviderAndExternalSceneId(provider, externalSceneId).map(this::toDomain);
    }

    @Override
    @Transactional
    public SarBurstEvidence saveBurst(SarBurstEvidence burst) {
        return toDomain(burstRepository.saveAndFlush(toEntity(burst)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SarBurstEvidence> findBurstsBySceneId(UUID sarSceneId) {
        return burstRepository.findBySarSceneIdOrderByRelativeBurstIdAsc(sarSceneId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public ProcessingRun saveProcessingRun(ProcessingRun run) {
        return toDomain(runRepository.saveAndFlush(toEntity(run)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProcessingRun> findProcessingRunById(UUID id) {
        return runRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProcessingRun> findProcessingRunByIdempotencyKey(String idempotencyKey) {
        return runRepository.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcessingRun> findProcessingRunsByAoiId(AoiId aoiId) {
        return runRepository.findByAoiIdOrderByCreatedAtDesc(aoiId.value()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public InSarProduct saveProduct(InSarProduct product) {
        return toDomain(productRepository.saveAndFlush(toEntity(product)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InSarProduct> findProductById(UUID id) {
        return productRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InSarProduct> findProductsByProcessingRunId(UUID processingRunId) {
        return productRepository.findByProcessingRunIdOrderByCreatedAtAsc(processingRunId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public ProductArtifact saveArtifact(ProductArtifact artifact) {
        return toDomain(artifactRepository.saveAndFlush(toEntity(artifact)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductArtifact> findArtifactsByProductId(UUID insarProductId) {
        return artifactRepository.findByInsarProductIdOrderByArtifactNameAsc(insarProductId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public ProductQualityAssessment saveQualityAssessment(ProductQualityAssessment assessment) {
        return toDomain(qualityRepository.saveAndFlush(toEntity(assessment)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductQualityAssessment> findQualityAssessmentById(UUID id) {
        return qualityRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductQualityAssessment> findQualityAssessmentsByProductId(UUID insarProductId) {
        return qualityRepository.findByInsarProductIdOrderByAssessedAtDesc(insarProductId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public LosObservation saveLosObservation(LosObservation observation) {
        return toDomain(losRepository.saveAndFlush(toEntity(observation)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LosObservation> findLosObservationById(UUID id) {
        return losRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LosObservation> findLosObservationsByProductId(UUID insarProductId) {
        return losRepository.findByInsarProductIdOrderByCreatedAtAsc(insarProductId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public TechnicalInterpretation saveTechnicalInterpretation(TechnicalInterpretation interpretation) {
        return toDomain(interpretationRepository.saveAndFlush(toEntity(interpretation)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TechnicalInterpretation> findInterpretationsByObservationId(UUID losObservationId) {
        return interpretationRepository.findByLosObservationIdOrderByInterpretationVersionAsc(losObservationId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ScientificEvidenceChain> findEvidenceChainByProcessingRunId(UUID processingRunId) {
        Optional<ProcessingRun> maybeRun = findProcessingRunById(processingRunId);
        if (maybeRun.isEmpty()) {
            return Optional.empty();
        }
        ProcessingRun run = maybeRun.get();

        SarSceneEvidence refScene = sceneRepository.findById(run.referenceSceneId())
                .map(this::toDomain)
                .orElseThrow(() -> new IllegalStateException("Cena de referência não encontrada: " + run.referenceSceneId()));
        SarSceneEvidence secScene = sceneRepository.findById(run.secondarySceneId())
                .map(this::toDomain)
                .orElseThrow(() -> new IllegalStateException("Cena secundária não encontrada: " + run.secondarySceneId()));

        SarBurstEvidence refBurst = run.referenceBurstId() != null
                ? burstRepository.findById(run.referenceBurstId()).map(this::toDomain).orElse(null)
                : null;
        SarBurstEvidence secBurst = run.secondaryBurstId() != null
                ? burstRepository.findById(run.secondaryBurstId()).map(this::toDomain).orElse(null)
                : null;

        List<InSarProduct> products = findProductsByProcessingRunId(run.id());
        Map<UUID, List<ProductArtifact>> artifactsByProduct = new LinkedHashMap<>();
        Map<UUID, List<ProductQualityAssessment>> qaByProduct = new LinkedHashMap<>();
        Map<UUID, List<LosObservation>> obsByProduct = new LinkedHashMap<>();
        Map<UUID, List<TechnicalInterpretation>> interpByObs = new LinkedHashMap<>();

        for (InSarProduct product : products) {
            artifactsByProduct.put(product.id(), findArtifactsByProductId(product.id()));
            qaByProduct.put(product.id(), findQualityAssessmentsByProductId(product.id()));
            List<LosObservation> observations = findLosObservationsByProductId(product.id());
            obsByProduct.put(product.id(), observations);
            for (LosObservation obs : observations) {
                interpByObs.put(obs.id(), findInterpretationsByObservationId(obs.id()));
            }
        }

        return Optional.of(new ScientificEvidenceChain(
                run.aoiId(),
                refScene,
                secScene,
                refBurst,
                secBurst,
                run,
                products,
                artifactsByProduct,
                qaByProduct,
                obsByProduct,
                interpByObs
        ));
    }

    private SarSceneJpaEntity toEntity(SarSceneEvidence s) {
        SarSceneJpaEntity e = new SarSceneJpaEntity();
        e.setId(s.id());
        e.setProvider(s.provider());
        e.setExternalSceneId(s.externalSceneId());
        e.setSensor(s.sensor());
        e.setProductType(s.productType());
        e.setBeamMode(s.beamMode());
        e.setPolarization(s.polarization());
        e.setAcquisitionStart(s.acquisitionStart());
        e.setAcquisitionEnd(s.acquisitionEnd());
        e.setRelativeOrbit(s.relativeOrbit());
        e.setOrbitDirection(s.orbitDirection().name());
        e.setFootprintWgs84(s.footprint().jtsPolygon());
        e.setSourceMetadata(s.sourceMetadata());
        e.setProvenanceSource(s.provenanceSource());
        e.setCreatedAt(s.createdAt());
        e.setUpdatedAt(s.updatedAt());
        return e;
    }

    private SarSceneEvidence toDomain(SarSceneJpaEntity e) {
        return new SarSceneEvidence(
                e.getId(),
                e.getProvider(),
                e.getExternalSceneId(),
                e.getSensor(),
                e.getProductType(),
                e.getBeamMode(),
                e.getPolarization(),
                e.getAcquisitionStart(),
                e.getAcquisitionEnd(),
                e.getRelativeOrbit(),
                OrbitDirection.valueOf(e.getOrbitDirection()),
                PolygonGeometry.fromJts(e.getFootprintWgs84()),
                e.getSourceMetadata(),
                e.getProvenanceSource(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    private SarBurstJpaEntity toEntity(SarBurstEvidence b) {
        SarBurstJpaEntity e = new SarBurstJpaEntity();
        e.setId(b.id());
        e.setSarSceneId(b.sarSceneId());
        e.setExternalBurstId(b.externalBurstId());
        e.setRelativeBurstId(b.relativeBurstId());
        e.setSubswath(b.subswath());
        e.setPolarization(b.polarization());
        e.setAcquisitionTime(b.acquisitionTime());
        e.setFootprintWgs84(b.footprint().jtsPolygon());
        e.setNominalAoiCoveragePct(b.nominalAoiCoveragePct());
        e.setCreatedAt(b.createdAt());
        return e;
    }

    private SarBurstEvidence toDomain(SarBurstJpaEntity e) {
        return new SarBurstEvidence(
                e.getId(),
                e.getSarSceneId(),
                e.getExternalBurstId(),
                e.getRelativeBurstId(),
                e.getSubswath(),
                e.getPolarization(),
                e.getAcquisitionTime(),
                PolygonGeometry.fromJts(e.getFootprintWgs84()),
                e.getNominalAoiCoveragePct(),
                e.getCreatedAt()
        );
    }

    private ProcessingRunJpaEntity toEntity(ProcessingRun r) {
        ProcessingRunJpaEntity e = new ProcessingRunJpaEntity();
        e.setId(r.id());
        e.setAoiId(r.aoiId().value());
        e.setInsarJobId(r.insarJobId());
        e.setReferenceSceneId(r.referenceSceneId());
        e.setSecondarySceneId(r.secondarySceneId());
        e.setReferenceBurstId(r.referenceBurstId());
        e.setSecondaryBurstId(r.secondaryBurstId());
        e.setModality(r.modality().name());
        e.setPipelineName(r.pipelineName());
        e.setPipelineVersion(r.pipelineVersion());
        e.setParametersJson(r.parameters());
        e.setRunStatus(r.runStatus().name());
        e.setIdempotencyKey(r.idempotencyKey());
        e.setCorrelationId(r.correlationId());
        e.setFailureReason(r.failureReason());
        e.setStartedAt(r.startedAt());
        e.setCompletedAt(r.completedAt());
        e.setCreatedAt(r.createdAt());
        e.setUpdatedAt(r.updatedAt());
        return e;
    }

    private ProcessingRun toDomain(ProcessingRunJpaEntity e) {
        return new ProcessingRun(
                e.getId(),
                AoiId.of(e.getAoiId()),
                e.getInsarJobId(),
                e.getReferenceSceneId(),
                e.getSecondarySceneId(),
                e.getReferenceBurstId(),
                e.getSecondaryBurstId(),
                ProcessingRunModality.valueOf(e.getModality()),
                e.getPipelineName(),
                e.getPipelineVersion(),
                e.getParametersJson(),
                ProcessingRunStatus.valueOf(e.getRunStatus()),
                e.getIdempotencyKey(),
                e.getCorrelationId(),
                e.getFailureReason(),
                e.getStartedAt(),
                e.getCompletedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    private InSarProductJpaEntity toEntity(InSarProduct p) {
        InSarProductJpaEntity e = new InSarProductJpaEntity();
        e.setId(p.id());
        e.setProcessingRunId(p.processingRunId());
        e.setProductType(p.productType().name());
        e.setTemporalStart(p.temporalStart());
        e.setTemporalEnd(p.temporalEnd());
        e.setMeasurementComponent(p.measurementComponent().name());
        e.setCrs(p.crs());
        e.setUnit(p.unit());
        e.setCoverageWgs84(p.coverage().jtsPolygon());
        e.setProductVersion(p.productVersion());
        e.setProvenanceJson(p.provenance());
        e.setCreatedAt(p.createdAt());
        return e;
    }

    private InSarProduct toDomain(InSarProductJpaEntity e) {
        return new InSarProduct(
                e.getId(),
                e.getProcessingRunId(),
                InSarProductType.valueOf(e.getProductType()),
                e.getTemporalStart(),
                e.getTemporalEnd(),
                MeasurementComponent.valueOf(e.getMeasurementComponent()),
                e.getCrs(),
                e.getUnit(),
                PolygonGeometry.fromJts(e.getCoverageWgs84()),
                e.getProductVersion(),
                e.getProvenanceJson(),
                e.getCreatedAt()
        );
    }

    private ProductArtifactJpaEntity toEntity(ProductArtifact a) {
        ProductArtifactJpaEntity e = new ProductArtifactJpaEntity();
        e.setId(a.id());
        e.setInsarProductId(a.insarProductId());
        e.setArtifactName(a.artifactName());
        e.setArtifactType(a.artifactType().name());
        e.setStorageUri(a.storageUri());
        e.setSizeBytes(a.sizeBytes());
        e.setChecksumSha256(a.checksum().value());
        e.setCrs(a.crs());
        e.setNodataValue(a.nodataValue());
        e.setSpatialResolutionM(a.spatialResolutionMeters());
        e.setCreatedAt(a.createdAt());
        return e;
    }

    private ProductArtifact toDomain(ProductArtifactJpaEntity e) {
        return new ProductArtifact(
                e.getId(),
                e.getInsarProductId(),
                e.getArtifactName(),
                ArtifactType.valueOf(e.getArtifactType()),
                e.getStorageUri(),
                e.getSizeBytes(),
                new Sha256Checksum(e.getChecksumSha256()),
                e.getCrs(),
                e.getNodataValue(),
                e.getSpatialResolutionM(),
                e.getCreatedAt()
        );
    }

    private ProductQualityAssessmentJpaEntity toEntity(ProductQualityAssessment q) {
        ProductQualityAssessmentJpaEntity e = new ProductQualityAssessmentJpaEntity();
        e.setId(q.id());
        e.setInsarProductId(q.insarProductId());
        e.setCoherenceMin(q.coherenceMin());
        e.setCoherenceMax(q.coherenceMax());
        e.setCoherenceMean(q.coherenceMean());
        e.setValidPixels(q.validPixels());
        e.setTotalPixels(q.totalPixels());
        e.setAoiCoveragePct(q.aoiCoveragePct());
        e.setPhaseIntegrityValid(q.phaseIntegrityValid());
        e.setQaVerdict(q.qaVerdict().name());
        e.setWarningsJson(q.warnings());
        e.setLimitationsJson(q.limitations());
        e.setRuleVersion(q.ruleVersion());
        e.setAssessedAt(q.assessedAt());
        return e;
    }

    private ProductQualityAssessment toDomain(ProductQualityAssessmentJpaEntity e) {
        return new ProductQualityAssessment(
                e.getId(),
                e.getInsarProductId(),
                e.getCoherenceMin(),
                e.getCoherenceMax(),
                e.getCoherenceMean(),
                e.getValidPixels(),
                e.getTotalPixels(),
                e.getAoiCoveragePct(),
                e.getPhaseIntegrityValid(),
                QualityVerdict.valueOf(e.getQaVerdict()),
                e.getWarningsJson(),
                e.getLimitationsJson(),
                e.getRuleVersion(),
                e.getAssessedAt()
        );
    }

    private LosObservationJpaEntity toEntity(LosObservation o) {
        LosObservationJpaEntity e = new LosObservationJpaEntity();
        e.setId(o.id());
        e.setInsarProductId(o.insarProductId());
        e.setQualityAssessmentId(o.qualityAssessmentId());
        e.setLocationWgs84(o.location().jtsGeometry());
        e.setLosValue(o.losValue());
        e.setUnit(o.unit().code());
        e.setObservationStart(o.observationStart());
        e.setObservationEnd(o.observationEnd());
        e.setMeasurementComponent(o.measurementComponent().name());
        e.setAcquisitionGeometryJson(o.acquisitionGeometry());
        e.setUncertaintyValue(o.uncertaintyValue());
        e.setUncertaintyUnit(o.uncertaintyUnit().code());
        e.setCreatedAt(o.createdAt());
        return e;
    }

    private LosObservation toDomain(LosObservationJpaEntity e) {
        return new LosObservation(
                e.getId(),
                e.getInsarProductId(),
                e.getQualityAssessmentId(),
                ObservationGeometry.fromJts(e.getLocationWgs84()),
                e.getLosValue(),
                LosUnit.fromCode(e.getUnit()),
                e.getObservationStart(),
                e.getObservationEnd(),
                MeasurementComponent.valueOf(e.getMeasurementComponent()),
                e.getAcquisitionGeometryJson(),
                e.getUncertaintyValue(),
                LosUnit.fromCode(e.getUncertaintyUnit()),
                e.getCreatedAt()
        );
    }

    private TechnicalInterpretationJpaEntity toEntity(TechnicalInterpretation t) {
        TechnicalInterpretationJpaEntity e = new TechnicalInterpretationJpaEntity();
        e.setId(t.id());
        e.setLosObservationId(t.losObservationId());
        e.setInsarProductId(t.insarProductId());
        e.setQualityAssessmentId(t.qualityAssessmentId());
        e.setConclusionText(t.conclusionText());
        e.setCaveatsText(t.caveatsText());
        e.setAuthorName(t.authorName());
        e.setAuthorRole(t.authorRole());
        e.setInterpretationVersion(t.interpretationVersion());
        e.setReviewStatus(t.reviewStatus().name());
        e.setCreatedAt(t.createdAt());
        e.setUpdatedAt(t.updatedAt());
        return e;
    }

    private TechnicalInterpretation toDomain(TechnicalInterpretationJpaEntity e) {
        return new TechnicalInterpretation(
                e.getId(),
                e.getLosObservationId(),
                e.getInsarProductId(),
                e.getQualityAssessmentId(),
                e.getConclusionText(),
                e.getCaveatsText(),
                e.getAuthorName(),
                e.getAuthorRole(),
                e.getInterpretationVersion(),
                ReviewStatus.valueOf(e.getReviewStatus()),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
