package com.ass.br.apiradar.evidence.domain.service;

import com.ass.br.apiradar.evidence.domain.model.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Motor determinístico de comparação de metadados entre duas evidências publicadas externas.
 * Avalia compatibilidade semântica sem converter unidades, inverter sinais ou inferir coincidência
 * espacial por proximidade textual.
 */
public class PublishedEvidenceComparisonEngine {

    public static final String RULE_VERSION = "published-evidence-comparison/v1";

    public PublishedEvidenceComparisonAssessment assess(PublishedEvidence left, PublishedEvidence right) {
        if (left == null || right == null) {
            throw new IllegalArgumentException("As duas evidências devem ser informadas para avaliação.");
        }
        if (Objects.equals(left.id(), right.id())) {
            throw new IllegalArgumentException("Selecione duas evidências distintas para comparar.");
        }

        PublishedEvidenceComparisonMetadata leftMeta = left.comparisonMetadata();
        PublishedEvidenceComparisonMetadata rightMeta = right.comparisonMetadata();
        List<ComparisonReason> reasons = new ArrayList<>();

        String quantityStatus = evaluateQuantity(left, right, leftMeta, rightMeta, reasons);
        String directionStatus = evaluateDirection(left, right, leftMeta, rightMeta, reasons);
        String unitDimensionStatus = evaluateUnitAndDimension(left, right, leftMeta, rightMeta, reasons);
        String periodStatus = evaluatePeriod(leftMeta, rightMeta, reasons);
        String areaStatus = evaluateReportedArea(leftMeta, rightMeta, reasons);
        String referenceStatus = evaluateMeasurementReference(left, right, leftMeta, rightMeta, reasons);
        String signStatus = evaluateSignConvention(leftMeta, rightMeta, reasons);

        boolean hasIncompatibility = reasons.stream()
                .anyMatch(r -> r.category() == ComparisonReasonCategory.INCOMPATIBILITY);
        boolean hasInsufficiency = reasons.stream()
                .anyMatch(r -> r.category() == ComparisonReasonCategory.INSUFFICIENCY);

        ComparisonClassification classification;
        if (hasIncompatibility) {
            classification = ComparisonClassification.NOT_DIRECTLY_COMPARABLE;
        } else if (hasInsufficiency) {
            classification = ComparisonClassification.INSUFFICIENT_DATA;
        } else {
            classification = ComparisonClassification.COMPARABLE_UNDER_RECORDED_CONDITIONS;
        }

        EvaluatedComparisonCriteria criteria = new EvaluatedComparisonCriteria(
                quantityStatus,
                directionStatus,
                unitDimensionStatus,
                periodStatus,
                areaStatus,
                referenceStatus,
                signStatus
        );

        String fingerprint = computeFingerprint(RULE_VERSION, classification, reasons, left, right, criteria);

        return new PublishedEvidenceComparisonAssessment(
                RULE_VERSION,
                fingerprint,
                classification,
                reasons,
                left,
                right,
                criteria
        );
    }

    private static String computeFingerprint(
            String ruleVersion,
            ComparisonClassification classification,
            List<ComparisonReason> reasons,
            PublishedEvidence left,
            PublishedEvidence right,
            EvaluatedComparisonCriteria criteria
    ) {
        StringBuilder canonical = new StringBuilder();
        canonical.append(ruleVersion).append('|').append(classification.name()).append('|');
        for (ComparisonReason reason : reasons) {
            canonical.append(reason.code().name()).append(':').append(reason.category().name()).append(';');
        }
        canonical.append('|').append(criteria.toString()).append('|');
        appendEvidenceSignature(canonical, left);
        canonical.append('|');
        appendEvidenceSignature(canonical, right);

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível na JVM.", ex);
        }
    }

    private static void appendEvidenceSignature(StringBuilder sb, PublishedEvidence e) {
        sb.append(e.id()).append('#')
                .append(e.bibliographicReference()).append('#')
                .append(e.sourceUrl()).append('#')
                .append(e.sourceLocation()).append('#')
                .append(e.spatialScopeText()).append('#')
                .append(e.reportedPointOrArea()).append('#')
                .append(Objects.toString(e.sensorPlatform(), "")).append('#')
                .append(e.quantityMeasured()).append('#')
                .append(e.measurementDirection()).append('#')
                .append(e.reportedValueSummary()).append('#')
                .append(e.unit()).append('#')
                .append(e.observationPeriod()).append('#')
                .append(e.signConvention()).append('#')
                .append(e.spatialReference()).append('#')
                .append(e.spatialReferenceStatus().name()).append('#')
                .append(e.observationsAndLimitations()).append('#')
                .append(e.comparisonMetadata().toString()).append('#');
        for (PublishedEvidenceObservation obs : e.observations()) {
            sb.append(obs.displayOrder()).append(':')
                    .append(obs.valueText()).append(':')
                    .append(obs.unit()).append(':')
                    .append(obs.periodText()).append(':')
                    .append(Objects.toString(obs.notes(), "")).append(';');
        }
    }

    private String evaluateQuantity(
            PublishedEvidence left,
            PublishedEvidence right,
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        MeasurementQuantityCode lq = leftMeta.measurementQuantityCode();
        MeasurementQuantityCode rq = rightMeta.measurementQuantityCode();
        if (lq == null || rq == null) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_QUANTITY_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "A classificação estruturada da grandeza não foi confirmada em ambas as evidências."
            ));
            return "NOT_CONFIRMED";
        }
        if (lq != rq) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_QUANTITY_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As evidências informam grandezas diferentes: "
                            + left.quantityMeasured() + " e " + right.quantityMeasured() + "."
            ));
            return "DIFFERENT";
        }
        return "COMPATIBLE";
    }

    private String evaluateDirection(
            PublishedEvidence left,
            PublishedEvidence right,
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        MeasurementDirectionCode ld = leftMeta.measurementDirectionCode();
        MeasurementDirectionCode rd = rightMeta.measurementDirectionCode();
        if (ld == null || rd == null) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_DIRECTION_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "A direção/componente estruturado de medição não foi confirmado em ambas as evidências."
            ));
            return "NOT_CONFIRMED";
        }
        if (ld != rd) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_DIRECTION_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As direções/componentes de medição são diferentes: "
                            + left.measurementDirection() + " e " + right.measurementDirection() + "."
            ));
            return "DIFFERENT";
        }
        return "COMPATIBLE";
    }

    private String evaluateUnitAndDimension(
            PublishedEvidence left,
            PublishedEvidence right,
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        UnitDimensionCode lu = leftMeta.unitDimensionCode();
        UnitDimensionCode ru = rightMeta.unitDimensionCode();
        String leftUnit = normalizeToken(left.unit());
        String rightUnit = normalizeToken(right.unit());
        if (lu == null || ru == null || leftUnit == null || rightUnit == null) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.UNIT_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "A dimensão estruturada da unidade não foi classificada em ambas as evidências."
            ));
            return "NOT_CONFIRMED";
        }
        if (lu != ru) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.UNIT_DIMENSION_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As unidades possuem dimensões semânticas incompatíveis: "
                            + left.unit() + " (" + lu.labelPt() + ") e "
                            + right.unit() + " (" + ru.labelPt() + ")."
            ));
            return "DIFFERENT";
        }
        if (!leftUnit.equals(rightUnit)) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.UNIT_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As unidades diferem (" + left.unit() + " vs " + right.unit()
                            + ") e o motor v1 não realiza conversão automática."
            ));
            return "DIFFERENT";
        }
        return "COMPATIBLE";
    }

    private String evaluatePeriod(
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        String lStart = leftMeta.periodStartIso();
        String lEnd = leftMeta.periodEndIso();
        String rStart = rightMeta.periodStartIso();
        String rEnd = rightMeta.periodEndIso();

        if (lStart == null || lEnd == null || rStart == null || rEnd == null) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.PERIOD_MISSING,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "Os limites temporais estruturados não foram informados em ambas as evidências."
            ));
            return "DIFFERENT_OR_INCOMPLETE";
        }

        if (!lStart.equals(rStart) || !lEnd.equals(rEnd)) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.PERIOD_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "Os períodos estruturados de observação diferem ("
                            + lStart + " a " + lEnd + " vs " + rStart + " a " + rEnd + ")."
            ));
            return "DIFFERENT_OR_INCOMPLETE";
        }

        if (leftMeta.periodGranularity() == PeriodGranularity.APPROXIMATE
                || rightMeta.periodGranularity() == PeriodGranularity.APPROXIMATE) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.PERIOD_MISSING,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "Ao menos uma evidência possui granularidade temporal aproximada sem precisão exata confirmada."
            ));
            return "DIFFERENT_OR_INCOMPLETE";
        }

        return "COMPATIBLE";
    }

    private String evaluateReportedArea(
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        String leftAreaCode = normalizeToken(leftMeta.reportedAreaCode());
        String rightAreaCode = normalizeToken(rightMeta.reportedAreaCode());

        boolean bothConfirmed = leftMeta.reportedAreaConfirmationStatus() == MetadataConfirmationStatus.CONFIRMED
                && rightMeta.reportedAreaConfirmationStatus() == MetadataConfirmationStatus.CONFIRMED
                && leftAreaCode != null
                && rightAreaCode != null;

        if (!bothConfirmed) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.REPORTED_AREA_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "A coincidência entre os pontos ou áreas medidos não foi confirmada por identificador estruturado."
            ));
            return "NOT_CONFIRMED";
        }

        if (!leftAreaCode.equals(rightAreaCode)) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.REPORTED_AREA_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "Os alvos espaciais confirmados são distintos ("
                            + leftMeta.reportedAreaCode() + " vs " + rightMeta.reportedAreaCode() + ")."
            ));
            return "DIFFERENT";
        }
        return "COMPATIBLE";
    }

    private String evaluateMeasurementReference(
            PublishedEvidence left,
            PublishedEvidence right,
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        String leftRefId = normalizeToken(leftMeta.measurementReferenceId());
        String rightRefId = normalizeToken(rightMeta.measurementReferenceId());

        boolean bothConfirmed = left.spatialReferenceStatus() == SpatialReferenceStatus.CONFIRMED
                && right.spatialReferenceStatus() == SpatialReferenceStatus.CONFIRMED
                && leftRefId != null
                && rightRefId != null;

        if (!bothConfirmed) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_REFERENCE_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "Não foi confirmada uma referência de medição comum (CRS ou proximidade textual não comprovam referência comum)."
            ));
            return "NOT_CONFIRMED";
        }

        if (!leftRefId.equals(rightRefId)) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.MEASUREMENT_REFERENCE_DIFFERENT,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As evidências utilizam referências de medição comprovadamente distintas ("
                            + leftMeta.measurementReferenceId() + " vs " + rightMeta.measurementReferenceId() + ")."
            ));
            return "DIFFERENT";
        }
        return "COMPATIBLE";
    }

    private String evaluateSignConvention(
            PublishedEvidenceComparisonMetadata leftMeta,
            PublishedEvidenceComparisonMetadata rightMeta,
            List<ComparisonReason> reasons
    ) {
        SignConventionPolarity lp = leftMeta.signConventionPolarity();
        SignConventionPolarity rp = rightMeta.signConventionPolarity();

        boolean bothConfirmed = leftMeta.signConventionStatus() == SignConventionStatus.CONFIRMED
                && rightMeta.signConventionStatus() == SignConventionStatus.CONFIRMED
                && lp != null && rp != null
                && lp != SignConventionPolarity.UNSPECIFIED
                && rp != SignConventionPolarity.UNSPECIFIED;

        if (!bothConfirmed) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.SIGN_CONVENTION_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "A convenção numérica de sinal não foi confirmada estruturalmente em ambas as evidências."
            ));
            return "NOT_CONFIRMED";
        }

        if (lp.isOppositeOf(rp)) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.SIGN_CONVENTION_OPPOSITE,
                    ComparisonReasonCategory.INCOMPATIBILITY,
                    "As evidências adotam convenções de sinal opostas (" + lp + " vs " + rp + ")."
            ));
            return "OPPOSITE";
        }

        if (lp != rp) {
            reasons.add(new ComparisonReason(
                    ComparisonReasonCode.SIGN_CONVENTION_NOT_CONFIRMED,
                    ComparisonReasonCategory.INSUFFICIENCY,
                    "As convenções de sinal confirmadas não possuem equivalência direta comprovada (" + lp + " vs " + rp + ")."
            ));
            return "NOT_CONFIRMED";
        }

        return "COMPATIBLE";
    }

    private static String normalizeToken(String raw) {
        return (raw == null || raw.isBlank()) ? null : raw.trim().toLowerCase(Locale.ROOT);
    }
}
