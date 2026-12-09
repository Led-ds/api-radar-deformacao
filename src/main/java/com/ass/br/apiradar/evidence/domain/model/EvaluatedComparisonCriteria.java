package com.ass.br.apiradar.evidence.domain.model;

/**
 * Resumo estruturado por critério avaliado entre as duas evidências comparadas.
 */
public record EvaluatedComparisonCriteria(
        String measurementQuantity,
        String measurementDirection,
        String unitDimension,
        String observationPeriod,
        String reportedArea,
        String measurementReference,
        String signConvention
) {
    public EvaluatedComparisonCriteria {
        measurementQuantity = DomainValidationSupport.requireNonBlank(measurementQuantity, "measurementQuantity");
        measurementDirection = DomainValidationSupport.requireNonBlank(measurementDirection, "measurementDirection");
        unitDimension = DomainValidationSupport.requireNonBlank(unitDimension, "unitDimension");
        observationPeriod = DomainValidationSupport.requireNonBlank(observationPeriod, "observationPeriod");
        reportedArea = DomainValidationSupport.requireNonBlank(reportedArea, "reportedArea");
        measurementReference = DomainValidationSupport.requireNonBlank(measurementReference, "measurementReference");
        signConvention = DomainValidationSupport.requireNonBlank(signConvention, "signConvention");
    }
}
