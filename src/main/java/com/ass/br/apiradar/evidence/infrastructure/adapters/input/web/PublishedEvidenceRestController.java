package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.application.PublishedEvidenceService;
import com.ass.br.apiradar.evidence.domain.model.EvidenceOrigin;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAnalysis;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAssessment;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonSheet;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;
import com.ass.br.apiradar.evidence.infrastructure.pdf.PublishedEvidencePdfGenerator;
import com.ass.br.apiradar.shared.infrastructure.security.OrganizationContextResolver;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Endpoints REST para registro, consulta, avaliação comparativa, histórico imutável e exportação PDF
 * exclusivamente de evidências publicadas externas (Grupo A).
 */
@RestController
@RequestMapping("/api/v1/published-evidences")
public class PublishedEvidenceRestController {

    private static final String PDF_FILENAME = "radarpp-ficha-comparacao-evidencias-publicadas.pdf";
    private static final String ANALYSIS_ID_HEADER = "X-Radar-Analysis-Id";

    private final PublishedEvidenceService service;
    private final PublishedEvidencePdfGenerator pdfGenerator;
    private final OrganizationContextResolver organizationContextResolver;

    public PublishedEvidenceRestController(
            PublishedEvidenceService service,
            PublishedEvidencePdfGenerator pdfGenerator,
            OrganizationContextResolver organizationContextResolver
    ) {
        this.service = service;
        this.pdfGenerator = pdfGenerator;
        this.organizationContextResolver = organizationContextResolver;
    }

    @PostMapping
    public ResponseEntity<PublishedEvidenceResponse> registerPublishedEvidence(
            @Valid @RequestBody CreatePublishedEvidenceRequest request
    ) {
        List<PublishedEvidenceObservation> observations = buildObservations(request);
        PublishedEvidence domainEvidence = new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                request.bibliographicReference(),
                request.sourceUrl(),
                request.sourceLocation(),
                request.spatialScopeText(),
                request.reportedPointOrArea(),
                request.sensorPlatform(),
                request.quantityMeasured(),
                request.measurementDirection(),
                request.reportedValueSummary(),
                request.unit(),
                request.observationPeriod(),
                request.signConvention(),
                request.spatialReference(),
                request.spatialReferenceStatus(),
                request.observationsAndLimitations(),
                Instant.now(),
                observations,
                request.toComparisonMetadata()
        );

        PublishedEvidence saved = service.register(domainEvidence);
        URI location = URI.create("/api/v1/published-evidences/" + saved.id());
        return ResponseEntity.created(location).body(PublishedEvidenceResponse.fromDomain(saved));
    }

    @GetMapping
    public ResponseEntity<List<PublishedEvidenceResponse>> listPublishedEvidences() {
        List<PublishedEvidenceResponse> responses = service.listAll().stream()
                .map(PublishedEvidenceResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PublishedEvidenceResponse> getPublishedEvidence(@PathVariable UUID id) {
        PublishedEvidence evidence = service.getById(id);
        return ResponseEntity.ok(PublishedEvidenceResponse.fromDomain(evidence));
    }

    @PostMapping("/comparison-assessments")
    public ResponseEntity<PublishedEvidenceComparisonAssessmentResponse> assessComparison(
            @Valid @RequestBody ComparisonAssessmentRequest request
    ) {
        PublishedEvidenceComparisonAssessment assessment = service.assessComparability(
                request.leftEvidenceId(),
                request.rightEvidenceId()
        );
        return ResponseEntity.ok(PublishedEvidenceComparisonAssessmentResponse.fromDomain(assessment));
    }

    @PostMapping("/comparison-sheet")
    public ResponseEntity<PublishedEvidenceComparisonSheetResponse> buildComparisonSheet(
            @Valid @RequestBody ComparisonSheetRequest request
    ) {
        PublishedEvidenceComparisonSheet sheet = service.buildComparisonSheet(
                request.evidenceIds(),
                request.title(),
                request.expectedAssessmentFingerprint()
        );
        return ResponseEntity.ok(PublishedEvidenceComparisonSheetResponse.fromDomain(sheet));
    }

    @PostMapping(value = "/comparison-sheet/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportComparisonSheetPdf(
            @Valid @RequestBody ComparisonSheetRequest request,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        PublishedEvidenceComparisonAnalysis savedAnalysis = service.saveOrReuseForPdfExport(
                organizationId,
                request.evidenceIds(),
                request.title(),
                request.expectedAssessmentFingerprint(),
                request.evaluationExecutionKey()
        );

        byte[] pdfBytes = pdfGenerator.generate(savedAnalysis.toComparisonSheet());

        HttpHeaders headers = buildPdfHeaders(PDF_FILENAME, pdfBytes.length);
        headers.set(ANALYSIS_ID_HEADER, savedAnalysis.id().toString());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @PostMapping("/comparison-analyses")
    public ResponseEntity<ComparisonAnalysisDetailResponse> saveComparisonAnalysis(
            @Valid @RequestBody SaveComparisonAnalysisRequest request,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        PublishedEvidenceService.ComparisonAnalysisSaveResult result = service.saveComparisonAnalysis(
                organizationId,
                request.leftEvidenceId(),
                request.rightEvidenceId(),
                request.title(),
                request.expectedAssessmentFingerprint(),
                request.evaluationExecutionKey()
        );
        PublishedEvidenceService.EvidenceAvailability availability =
                service.checkCurrentEvidencesAvailability(result.analysis());
        ComparisonAnalysisDetailResponse body = ComparisonAnalysisDetailResponse.fromDomain(
                result.analysis(),
                availability.leftEvidenceAvailable(),
                availability.rightEvidenceAvailable()
        );

        if (result.created()) {
            URI location = URI.create("/api/v1/published-evidences/comparison-analyses/" + result.analysis().id());
            return ResponseEntity.created(location).body(body);
        }
        return ResponseEntity.ok(body);
    }

    @GetMapping("/comparison-analyses")
    public ResponseEntity<List<ComparisonAnalysisSummaryResponse>> listComparisonHistory(
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        List<ComparisonAnalysisSummaryResponse> items = service.listComparisonHistory(organizationId).stream()
                .map(ComparisonAnalysisSummaryResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(items);
    }

    @GetMapping("/comparison-analyses/{analysisId}")
    public ResponseEntity<ComparisonAnalysisDetailResponse> getComparisonAnalysisDetail(
            @PathVariable UUID analysisId,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        PublishedEvidenceComparisonAnalysis analysis = service.getComparisonAnalysisDetail(organizationId, analysisId);
        PublishedEvidenceService.EvidenceAvailability availability =
                service.checkCurrentEvidencesAvailability(analysis);
        return ResponseEntity.ok(ComparisonAnalysisDetailResponse.fromDomain(
                analysis,
                availability.leftEvidenceAvailable(),
                availability.rightEvidenceAvailable()
        ));
    }

    @GetMapping(value = "/comparison-analyses/{analysisId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportSavedComparisonAnalysisPdf(
            @PathVariable UUID analysisId,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        PublishedEvidenceComparisonAnalysis analysis = service.getComparisonAnalysisDetail(organizationId, analysisId);
        byte[] pdfBytes = pdfGenerator.generate(analysis.toComparisonSheet());

        String filename = "radarpp-ficha-analise-" + analysis.id().toString().substring(0, 8) + ".pdf";
        HttpHeaders headers = buildPdfHeaders(filename, pdfBytes.length);
        headers.set(ANALYSIS_ID_HEADER, analysis.id().toString());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @PostMapping("/comparison-analyses/{analysisId}/re-evaluate")
    public ResponseEntity<ComparisonAnalysisDetailResponse> reEvaluateFromHistory(
            @PathVariable UUID analysisId,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationIdHeader
    ) {
        UUID organizationId = organizationContextResolver.resolveOrganizationId(organizationIdHeader).value();
        PublishedEvidenceComparisonAnalysis created = service.reEvaluateFromHistory(organizationId, analysisId);
        PublishedEvidenceService.EvidenceAvailability availability =
                service.checkCurrentEvidencesAvailability(created);
        URI location = URI.create("/api/v1/published-evidences/comparison-analyses/" + created.id());
        return ResponseEntity.created(location).body(ComparisonAnalysisDetailResponse.fromDomain(
                created,
                availability.leftEvidenceAvailable(),
                availability.rightEvidenceAvailable()
        ));
    }

    private HttpHeaders buildPdfHeaders(String filename, int contentLength) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
        );
        headers.setContentLength(contentLength);
        return headers;
    }

    private List<PublishedEvidenceObservation> buildObservations(CreatePublishedEvidenceRequest request) {
        List<CreatePublishedEvidenceRequest.ObservationItemRequest> items = request.observations();
        if (items == null || items.isEmpty()) {
            return List.of(new PublishedEvidenceObservation(
                    UUID.randomUUID(),
                    1,
                    request.reportedValueSummary(),
                    request.unit(),
                    request.observationPeriod(),
                    null
            ));
        }

        List<PublishedEvidenceObservation> result = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            CreatePublishedEvidenceRequest.ObservationItemRequest item = items.get(i);
            int order = (item.displayOrder() != null) ? item.displayOrder() : (i + 1);
            result.add(new PublishedEvidenceObservation(
                    UUID.randomUUID(),
                    order,
                    item.valueText(),
                    item.unit(),
                    item.periodText(),
                    item.notes()
            ));
        }
        return result;
    }
}
