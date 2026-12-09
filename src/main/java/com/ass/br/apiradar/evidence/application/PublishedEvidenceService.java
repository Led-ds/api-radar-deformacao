package com.ass.br.apiradar.evidence.application;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAssessment;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonSheet;
import com.ass.br.apiradar.evidence.domain.ports.output.PublishedEvidenceComparisonHistoryPort;
import com.ass.br.apiradar.evidence.domain.ports.output.PublishedEvidenceRepositoryPort;
import com.ass.br.apiradar.evidence.domain.service.PublishedEvidenceComparisonEngine;
import com.ass.br.apiradar.shared.domain.exceptions.EntityNotFoundException;
import com.ass.br.apiradar.shared.domain.exceptions.StaleComparisonAssessmentException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Serviço de aplicação para cadastro, consulta, avaliação comparativa, histórico imutável
 * e montagem de ficha lado a lado de evidências publicadas externas (Grupo A).
 */
@Service
public class PublishedEvidenceService {

    private final PublishedEvidenceRepositoryPort repositoryPort;
    private final PublishedEvidenceComparisonHistoryPort historyPort;
    private final PublishedEvidenceComparisonEngine comparisonEngine;

    public PublishedEvidenceService(
            PublishedEvidenceRepositoryPort repositoryPort,
            PublishedEvidenceComparisonHistoryPort historyPort
    ) {
        this.repositoryPort = repositoryPort;
        this.historyPort = historyPort;
        this.comparisonEngine = new PublishedEvidenceComparisonEngine();
    }

    public record ComparisonAnalysisSaveResult(
            PublishedEvidenceComparisonAnalysis analysis,
            boolean created
    ) {
    }

    public record EvidenceAvailability(
            boolean leftEvidenceAvailable,
            boolean rightEvidenceAvailable
    ) {
    }

    @Transactional
    public PublishedEvidence register(PublishedEvidence evidence) {
        return repositoryPort.save(evidence);
    }

    @Transactional(readOnly = true)
    public List<PublishedEvidence> listAll() {
        return repositoryPort.findAllOrderedByRegistration();
    }

    @Transactional(readOnly = true)
    public PublishedEvidence getById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("id não pode ser nulo.");
        }
        return repositoryPort.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evidência publicada não encontrada: " + id));
    }

    @Transactional(readOnly = true)
    public PublishedEvidenceComparisonSheet buildComparisonSheet(List<UUID> evidenceIds, String customTitle) {
        return buildComparisonSheet(evidenceIds, customTitle, null);
    }

    @Transactional(readOnly = true)
    public PublishedEvidenceComparisonSheet buildComparisonSheet(
            List<UUID> evidenceIds,
            String customTitle,
            String expectedAssessmentFingerprint
    ) {
        List<UUID> orderedIds = validateDistinctPairIds(evidenceIds);
        PublishedEvidenceComparisonAssessment assessment = assessComparability(orderedIds.get(0), orderedIds.get(1));
        assertFreshAssessment(assessment, expectedAssessmentFingerprint);

        String title = (customTitle == null || customTitle.isBlank())
                ? "Radar++ — Ficha Comparativa de Evidências Publicadas"
                : customTitle.trim();

        return PublishedEvidenceComparisonSheet.fromAssessment(title, Instant.now(), assessment);
    }

    @Transactional(readOnly = true)
    public PublishedEvidenceComparisonAssessment assessComparability(UUID leftEvidenceId, UUID rightEvidenceId) {
        if (leftEvidenceId == null || rightEvidenceId == null) {
            throw new IllegalArgumentException("Os identificadores das duas evidências devem ser informados.");
        }
        if (leftEvidenceId.equals(rightEvidenceId)) {
            throw new IllegalArgumentException("Selecione duas evidências distintas para comparação.");
        }
        PublishedEvidence left = repositoryPort.findById(leftEvidenceId)
                .orElseThrow(() -> new EntityNotFoundException("Evidência publicada não encontrada: " + leftEvidenceId));
        PublishedEvidence right = repositoryPort.findById(rightEvidenceId)
                .orElseThrow(() -> new EntityNotFoundException("Evidência publicada não encontrada: " + rightEvidenceId));
        return comparisonEngine.assess(left, right);
    }

    /**
     * Salva um registro histórico imutável para a execução atual da avaliação exibida,
     * impedindo persistência quando os dados subjacentes mudaram após a visualização.
     */
    @Transactional
    public ComparisonAnalysisSaveResult saveComparisonAnalysis(
            UUID organizationId,
            UUID leftEvidenceId,
            UUID rightEvidenceId,
            String customTitle,
            String expectedAssessmentFingerprint,
            String evaluationExecutionKey
    ) {
        if (organizationId == null) {
            throw new IllegalArgumentException("organizationId é obrigatório.");
        }
        if (expectedAssessmentFingerprint == null || expectedAssessmentFingerprint.isBlank()) {
            throw new IllegalArgumentException(
                    "expectedAssessmentFingerprint é obrigatório para confirmar que a avaliação exibida permanece atual."
            );
        }

        PublishedEvidenceComparisonAssessment currentAssessment = assessComparability(leftEvidenceId, rightEvidenceId);
        assertFreshAssessment(currentAssessment, expectedAssessmentFingerprint);

        return persistOrReuseAnalysis(
                organizationId,
                customTitle,
                evaluationExecutionKey,
                null,
                currentAssessment
        );
    }

    /**
     * Fluxo atômico de auto-save antes da exportação direta de PDF:
     * valida que a avaliação exibida continua atual, grava/reutiliza o registro histórico
     * e devolve o registro salvo para renderização do PDF sem recalcular.
     */
    @Transactional
    public PublishedEvidenceComparisonAnalysis saveOrReuseForPdfExport(
            UUID organizationId,
            List<UUID> evidenceIds,
            String customTitle,
            String expectedAssessmentFingerprint,
            String evaluationExecutionKey
    ) {
        if (organizationId == null) {
            throw new IllegalArgumentException("organizationId é obrigatório.");
        }
        List<UUID> orderedIds = validateDistinctPairIds(evidenceIds);
        PublishedEvidenceComparisonAssessment currentAssessment = assessComparability(
                orderedIds.get(0), orderedIds.get(1));
        assertFreshAssessment(currentAssessment, expectedAssessmentFingerprint);

        return persistOrReuseAnalysis(
                organizationId,
                customTitle,
                evaluationExecutionKey,
                null,
                currentAssessment
        ).analysis();
    }

    @Transactional(readOnly = true)
    public List<PublishedEvidenceComparisonAnalysis> listComparisonHistory(UUID organizationId) {
        if (organizationId == null) {
            throw new IllegalArgumentException("organizationId é obrigatório.");
        }
        return historyPort.findAllByOrganizationIdOrderedByRecent(organizationId);
    }

    @Transactional(readOnly = true)
    public PublishedEvidenceComparisonAnalysis getComparisonAnalysisDetail(UUID organizationId, UUID analysisId) {
        if (organizationId == null || analysisId == null) {
            throw new IllegalArgumentException("organizationId e analysisId são obrigatórios.");
        }
        return historyPort.findByIdAndOrganizationId(analysisId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Análise comparativa não encontrada no histórico."));
    }

    @Transactional(readOnly = true)
    public EvidenceAvailability checkCurrentEvidencesAvailability(PublishedEvidenceComparisonAnalysis analysis) {
        boolean leftOk = repositoryPort.findById(analysis.leftEvidenceId()).isPresent();
        boolean rightOk = repositoryPort.findById(analysis.rightEvidenceId()).isPresent();
        return new EvidenceAvailability(leftOk, rightOk);
    }

    @Transactional
    public PublishedEvidenceComparisonAnalysis reEvaluateFromHistory(UUID organizationId, UUID previousAnalysisId) {
        PublishedEvidenceComparisonAnalysis previous = getComparisonAnalysisDetail(organizationId, previousAnalysisId);

        PublishedEvidence currentLeft = repositoryPort.findById(previous.leftEvidenceId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Não foi possível reavaliar porque o estudo '" + previous.leftBibliographicReference()
                                + "' não está mais disponível nos registros atuais. A análise salva continua acessível no histórico."
                ));

        PublishedEvidence currentRight = repositoryPort.findById(previous.rightEvidenceId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Não foi possível reavaliar porque o estudo '" + previous.rightBibliographicReference()
                                + "' não está mais disponível nos registros atuais. A análise salva continua acessível no histórico."
                ));

        PublishedEvidenceComparisonAssessment updated = comparisonEngine.assess(currentLeft, currentRight);
        PublishedEvidenceComparisonAnalysis nextEntry = PublishedEvidenceComparisonAnalysis.fromAssessment(
                organizationId,
                previous.title(),
                Instant.now().truncatedTo(ChronoUnit.MICROS),
                UUID.randomUUID().toString(),
                previous.id(),
                updated
        );
        return historyPort.save(nextEntry);
    }

    private ComparisonAnalysisSaveResult persistOrReuseAnalysis(
            UUID organizationId,
            String customTitle,
            String evaluationExecutionKey,
            UUID previousAnalysisId,
            PublishedEvidenceComparisonAssessment assessment
    ) {
        String normalizedKey = (evaluationExecutionKey == null || evaluationExecutionKey.isBlank())
                ? UUID.randomUUID().toString()
                : evaluationExecutionKey.trim();

        Optional<PublishedEvidenceComparisonAnalysis> existing =
                historyPort.findByOrganizationIdAndExecutionKey(organizationId, normalizedKey);
        if (existing.isPresent() && existing.get().assessmentFingerprint().equals(assessment.assessmentFingerprint())) {
            return new ComparisonAnalysisSaveResult(existing.get(), false);
        }

        PublishedEvidenceComparisonAnalysis candidate = PublishedEvidenceComparisonAnalysis.fromAssessment(
                organizationId,
                customTitle,
                Instant.now().truncatedTo(ChronoUnit.MICROS),
                normalizedKey,
                previousAnalysisId,
                assessment
        );

        try {
            PublishedEvidenceComparisonAnalysis saved = historyPort.save(candidate);
            return new ComparisonAnalysisSaveResult(saved, true);
        } catch (DataIntegrityViolationException ex) {
            Optional<PublishedEvidenceComparisonAnalysis> concurrent =
                    historyPort.findByOrganizationIdAndExecutionKey(organizationId, normalizedKey);
            if (concurrent.isPresent()
                    && concurrent.get().assessmentFingerprint().equals(assessment.assessmentFingerprint())) {
                return new ComparisonAnalysisSaveResult(concurrent.get(), false);
            }
            throw ex;
        }
    }

    private List<UUID> validateDistinctPairIds(List<UUID> evidenceIds) {
        if (evidenceIds == null || evidenceIds.isEmpty()) {
            throw new IllegalArgumentException("Informe duas evidências publicadas para montar a ficha.");
        }
        Set<UUID> uniqueIds = new LinkedHashSet<>();
        for (UUID id : evidenceIds) {
            if (id == null) {
                throw new IllegalArgumentException("Identificador de evidência nulo na lista de seleção.");
            }
            if (!uniqueIds.add(id)) {
                throw new IllegalArgumentException("Evidência duplicada na seleção: " + id);
            }
        }
        if (uniqueIds.size() != 2) {
            throw new IllegalArgumentException("Selecione exatamente duas evidências publicadas distintas para montar a ficha.");
        }
        return List.copyOf(uniqueIds);
    }

    private void assertFreshAssessment(
            PublishedEvidenceComparisonAssessment currentAssessment,
            String expectedAssessmentFingerprint
    ) {
        if (expectedAssessmentFingerprint != null && !expectedAssessmentFingerprint.isBlank()
                && !currentAssessment.assessmentFingerprint().equals(expectedAssessmentFingerprint.trim())) {
            throw new StaleComparisonAssessmentException(
                    "Os dados do par foram alterados desde a visualização. Avalie novamente na tela antes de salvar ou gerar o PDF."
            );
        }
    }
}
