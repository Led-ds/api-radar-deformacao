package com.ass.br.apiradar.evidence.domain.model;

/**
 * Metadados estruturados opcionais que complementam os textos originais de uma evidência publicada
 * para derivação determinística e rastreável de comparabilidade.
 */
public record PublishedEvidenceComparisonMetadata(
        MeasurementQuantityCode measurementQuantityCode,
        MeasurementDirectionCode measurementDirectionCode,
        UnitDimensionCode unitDimensionCode,
        String periodStartIso,
        String periodEndIso,
        PeriodGranularity periodGranularity,
        String reportedAreaCode,
        ReportedAreaType reportedAreaType,
        MetadataConfirmationStatus reportedAreaConfirmationStatus,
        String measurementReferenceId,
        SignConventionStatus signConventionStatus,
        SignConventionPolarity signConventionPolarity
) {
    public PublishedEvidenceComparisonMetadata {
        periodStartIso = normalizeOptional(periodStartIso);
        periodEndIso = normalizeOptional(periodEndIso);
        reportedAreaCode = normalizeOptional(reportedAreaCode);
        reportedAreaConfirmationStatus = (reportedAreaConfirmationStatus == null)
                ? MetadataConfirmationStatus.UNCONFIRMED
                : reportedAreaConfirmationStatus;
        measurementReferenceId = normalizeOptional(measurementReferenceId);
        signConventionStatus = (signConventionStatus == null)
                ? SignConventionStatus.UNCONFIRMED
                : signConventionStatus;
    }

    public static PublishedEvidenceComparisonMetadata unstructured() {
        return new PublishedEvidenceComparisonMetadata(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                MetadataConfirmationStatus.UNCONFIRMED,
                null,
                SignConventionStatus.UNCONFIRMED,
                null
        );
    }

    private static String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
