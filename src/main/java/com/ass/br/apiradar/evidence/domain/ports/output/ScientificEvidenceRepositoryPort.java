package com.ass.br.apiradar.evidence.domain.ports.output;

import com.ass.br.apiradar.evidence.domain.model.InSarProduct;
import com.ass.br.apiradar.evidence.domain.model.LosObservation;
import com.ass.br.apiradar.evidence.domain.model.ProcessingRun;
import com.ass.br.apiradar.evidence.domain.model.ProductArtifact;
import com.ass.br.apiradar.evidence.domain.model.ProductQualityAssessment;
import com.ass.br.apiradar.evidence.domain.model.SarBurstEvidence;
import com.ass.br.apiradar.evidence.domain.model.SarSceneEvidence;
import com.ass.br.apiradar.evidence.domain.model.ScientificEvidenceChain;
import com.ass.br.apiradar.evidence.domain.model.TechnicalInterpretation;
import com.ass.br.apiradar.shared.domain.model.AoiId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída hexagonal para persistência e recuperação da cadeia científica de evidências InSAR.
 */
public interface ScientificEvidenceRepositoryPort {

    SarSceneEvidence saveScene(SarSceneEvidence scene);

    Optional<SarSceneEvidence> findSceneById(UUID id);

    Optional<SarSceneEvidence> findSceneByProviderAndExternalId(String provider, String externalSceneId);

    SarBurstEvidence saveBurst(SarBurstEvidence burst);

    List<SarBurstEvidence> findBurstsBySceneId(UUID sarSceneId);

    ProcessingRun saveProcessingRun(ProcessingRun run);

    Optional<ProcessingRun> findProcessingRunById(UUID id);

    Optional<ProcessingRun> findProcessingRunByIdempotencyKey(String idempotencyKey);

    List<ProcessingRun> findProcessingRunsByAoiId(AoiId aoiId);

    InSarProduct saveProduct(InSarProduct product);

    Optional<InSarProduct> findProductById(UUID id);

    List<InSarProduct> findProductsByProcessingRunId(UUID processingRunId);

    ProductArtifact saveArtifact(ProductArtifact artifact);

    List<ProductArtifact> findArtifactsByProductId(UUID insarProductId);

    ProductQualityAssessment saveQualityAssessment(ProductQualityAssessment assessment);

    Optional<ProductQualityAssessment> findQualityAssessmentById(UUID id);

    List<ProductQualityAssessment> findQualityAssessmentsByProductId(UUID insarProductId);

    LosObservation saveLosObservation(LosObservation observation);

    Optional<LosObservation> findLosObservationById(UUID id);

    List<LosObservation> findLosObservationsByProductId(UUID insarProductId);

    TechnicalInterpretation saveTechnicalInterpretation(TechnicalInterpretation interpretation);

    List<TechnicalInterpretation> findInterpretationsByObservationId(UUID losObservationId);

    Optional<ScientificEvidenceChain> findEvidenceChainByProcessingRunId(UUID processingRunId);
}
