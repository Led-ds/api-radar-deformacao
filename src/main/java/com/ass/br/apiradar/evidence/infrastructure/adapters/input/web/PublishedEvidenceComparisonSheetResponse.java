package com.ass.br.apiradar.evidence.infrastructure.adapters.input.web;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonSheet;

import java.time.Instant;
import java.util.List;

public record PublishedEvidenceComparisonSheetResponse(
        String title,
        Instant generatedAt,
        String originGroup,
        String originGroupLabel,
        PublishedEvidenceComparisonAssessmentResponse assessment,
        List<String> methodologicalGuardrails,
        List<PublishedEvidenceResponse> evidences
) {
    public static PublishedEvidenceComparisonSheetResponse fromDomain(PublishedEvidenceComparisonSheet sheet) {
        return new PublishedEvidenceComparisonSheetResponse(
                sheet.title(),
                sheet.generatedAt(),
                sheet.originGroup().name(),
                sheet.originGroup().labelPt(),
                PublishedEvidenceComparisonAssessmentResponse.fromDomain(sheet.assessment()),
                sheet.methodologicalGuardrails(),
                sheet.evidences().stream().map(PublishedEvidenceResponse::fromDomain).toList()
        );
    }
}
