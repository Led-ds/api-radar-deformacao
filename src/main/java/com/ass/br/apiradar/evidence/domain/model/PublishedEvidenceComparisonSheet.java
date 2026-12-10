package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.evidence.domain.service.PublishedEvidenceComparisonEngine;

import java.time.Instant;
import java.util.List;

/**
 * Ficha comparativa lado a lado exclusivamente de evidências publicadas externas,
 * vinculada obrigatoriamente ao veredito derivado pelo motor de comparação do backend.
 */
public record PublishedEvidenceComparisonSheet(
        String title,
        Instant generatedAt,
        EvidenceOrigin originGroup,
        PublishedEvidenceComparisonAssessment assessment,
        List<String> methodologicalGuardrails,
        List<PublishedEvidence> evidences
) {
    public static final List<String> DEFAULT_GUARDRAILS = List.of(
            "Não subtrair valores nem calcular diferença entre séries ou fontes distintas.",
            "Não converter taxa estimada em deslocamento acumulado nem o inverso.",
            "Não converter medição em linha de visada (LOS) para projeção ou vice-versa sem transformação documentada.",
            "Não afirmar que se trata do mesmo ponto físico ou de referência espacial comum sem confirmação.",
            "Estes registros têm origem externa publicada e não constituem produto gerado pelo Radar++."
    );

    public PublishedEvidenceComparisonSheet {
        title = DomainValidationSupport.requireNonBlank(title, "title");
        generatedAt = DomainValidationSupport.requireNonNull(generatedAt, "generatedAt");
        originGroup = DomainValidationSupport.requireNonNull(originGroup, "originGroup");
        if (originGroup != EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE) {
            throw new IllegalArgumentException("A ficha desta etapa deve conter exclusivamente o grupo EXTERNAL_PUBLISHED_EVIDENCE.");
        }
        assessment = DomainValidationSupport.requireNonNull(assessment, "assessment");
        methodologicalGuardrails = DomainValidationSupport.immutableStringList(methodologicalGuardrails);

        if (evidences == null || evidences.size() != 2) {
            throw new IllegalArgumentException("A ficha comparativa requer exatamente duas evidências publicadas distintas.");
        }
        evidences = List.copyOf(evidences);
    }

    public static PublishedEvidenceComparisonSheet fromAssessment(
            String title,
            Instant generatedAt,
            PublishedEvidenceComparisonAssessment assessment
    ) {
        DomainValidationSupport.requireNonNull(assessment, "assessment");
        return new PublishedEvidenceComparisonSheet(
                title,
                generatedAt,
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                assessment,
                DEFAULT_GUARDRAILS,
                List.of(assessment.leftEvidence(), assessment.rightEvidence())
        );
    }

    public static PublishedEvidenceComparisonSheet fromExternalEvidences(
            String title,
            Instant generatedAt,
            List<PublishedEvidence> evidences
    ) {
        if (evidences == null || evidences.size() != 2) {
            throw new IllegalArgumentException("Selecione exatamente duas evidências publicadas distintas para compor a ficha.");
        }
        PublishedEvidenceComparisonAssessment derived = new PublishedEvidenceComparisonEngine()
                .assess(evidences.get(0), evidences.get(1));
        return fromAssessment(title, generatedAt, derived);
    }
}
