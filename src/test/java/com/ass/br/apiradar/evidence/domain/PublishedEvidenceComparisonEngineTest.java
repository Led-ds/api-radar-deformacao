package com.ass.br.apiradar.evidence.domain;

import com.ass.br.apiradar.evidence.domain.model.*;
import com.ass.br.apiradar.evidence.domain.service.PublishedEvidenceComparisonEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Motor de Comparação v1 — Regras Determinísticas de Comparabilidade")
class PublishedEvidenceComparisonEngineTest {

    private final PublishedEvidenceComparisonEngine engine = new PublishedEvidenceComparisonEngine();

    @Test
    @DisplayName("1. Bom Parto (Lima LOS acumulado × Vassileva taxa projetada): NOT_DIRECTLY_COMPARABLE com incompatibilidades e insuficiências")
    void shouldClassifyBomPartoPairAsNotDirectlyComparableWithBothReasonCategories() {
        PublishedEvidence lima = new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                "Lima et al. (2025)",
                "https://www.mdpi.com/2072-4292/17/24/3974#sec4",
                "§4.1 e Figuras 9–10",
                "Bom Parto, Maceió/AL",
                "Bom Parto, área A1, Maceió",
                "Sentinel-1A, órbita descendente",
                "deslocamento acumulado",
                "linha de visada (LOS)",
                "−201,2 mm acumulados",
                "mm",
                "2016–2024",
                "Preservar convenção de sinal reportada pelo artigo.",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Evidência externa publicada; não é resultado gerado pelo Radar++.",
                Instant.now(),
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, "−201,2", "mm", "2016–2024", null)),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.CUMULATIVE_DISPLACEMENT,
                        MeasurementDirectionCode.LINE_OF_SIGHT,
                        UnitDimensionCode.LENGTH,
                        "2016",
                        "2024",
                        PeriodGranularity.YEAR,
                        "BOM_PARTO_A1",
                        ReportedAreaType.AREA,
                        MetadataConfirmationStatus.PARTIALLY_DESCRIBED,
                        null,
                        SignConventionStatus.UNCONFIRMED,
                        SignConventionPolarity.UNSPECIFIED
                )
        );

        PublishedEvidence vassileva = new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                "Vassileva et al. (2021)",
                "https://gfzpublic.gfz.de/pubman/item/item_5006280_6/component/file_5006451/5006280.pdf#page=4",
                "resultados e Figuras 2 e 6",
                "Bom Parto e Levada, Maceió/AL",
                "área do ponto 2; afeta partes de Bom Parto e Levada",
                null,
                "taxa estimada em componente projetado da linha de visada",
                "componente projetado estimado",
                "aproximadamente 4 cm/ano para baixo até o início de 2020; aproximadamente 1 cm/ano depois",
                "cm/ano",
                "segundo bloco de observações, março de 2015 a novembro de 2020",
                "Descrever 'para baixo' conforme o artigo.",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Não usar 27 cm/ano; esse valor pertence a outra área.",
                Instant.now(),
                List.of(
                        new PublishedEvidenceObservation(UUID.randomUUID(), 1, "aproximadamente 4 para baixo", "cm/ano", "março de 2015 até início de 2020", null),
                        new PublishedEvidenceObservation(UUID.randomUUID(), 2, "aproximadamente 1 (por vezes próxima de zero)", "cm/ano", "após início de 2020 até novembro de 2020", null)
                ),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.ESTIMATED_RATE,
                        MeasurementDirectionCode.PROJECTED_SURFACE_COMPONENT,
                        UnitDimensionCode.LENGTH_PER_TIME,
                        "2015-03",
                        "2020-11",
                        PeriodGranularity.YEAR_MONTH,
                        "BOM_PARTO_LEVADA_P2",
                        ReportedAreaType.AREA,
                        MetadataConfirmationStatus.PARTIALLY_DESCRIBED,
                        null,
                        SignConventionStatus.QUALITATIVE_ONLY,
                        SignConventionPolarity.UNSPECIFIED
                )
        );

        PublishedEvidenceComparisonAssessment result = engine.assess(lima, vassileva);

        assertThat(result.ruleVersion()).isEqualTo("published-evidence-comparison/v1");
        assertThat(result.classification()).isEqualTo(ComparisonClassification.NOT_DIRECTLY_COMPARABLE);
        assertThat(result.reasons()).extracting(ComparisonReason::code).contains(
                ComparisonReasonCode.MEASUREMENT_QUANTITY_DIFFERENT,
                ComparisonReasonCode.MEASUREMENT_DIRECTION_DIFFERENT,
                ComparisonReasonCode.UNIT_DIMENSION_DIFFERENT,
                ComparisonReasonCode.PERIOD_DIFFERENT,
                ComparisonReasonCode.REPORTED_AREA_NOT_CONFIRMED,
                ComparisonReasonCode.MEASUREMENT_REFERENCE_NOT_CONFIRMED,
                ComparisonReasonCode.SIGN_CONVENTION_NOT_CONFIRMED
        );
    }

    @Test
    @DisplayName("2. Mesmo contexto confirmado e valores numéricos diferentes: COMPARABLE_UNDER_RECORDED_CONDITIONS")
    void shouldClassifyAsComparableWhenAllMetadataMatchDespiteDifferentNumbers() {
        PublishedEvidence left = buildCompatibleEvidence("Study A (2024)", "-150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        PublishedEvidence right = buildCompatibleEvidence("Study B (2025)", "-192.8", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);

        PublishedEvidenceComparisonAssessment result = engine.assess(left, right);

        assertThat(result.classification()).isEqualTo(ComparisonClassification.COMPARABLE_UNDER_RECORDED_CONDITIONS);
        assertThat(result.reasons()).isEmpty();
        assertThat(result.evaluatedCriteria().measurementQuantity()).isEqualTo("COMPATIBLE");
        assertThat(result.evaluatedCriteria().measurementReference()).isEqualTo("COMPATIBLE");
        assertThat(result.evaluatedCriteria().signConvention()).isEqualTo("COMPATIBLE");
    }

    @Test
    @DisplayName("3. Mesmo par e mesmos números, removendo confirmação da referência comum (mesmo texto 'Bom Parto / EPSG:4326'): INSUFFICIENT_DATA")
    void shouldClassifyAsInsufficientDataWhenCommonReferenceConfirmationIsRemoved() {
        PublishedEvidence left = buildCompatibleEvidence("Study A (2024)", "-150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        PublishedEvidence rightUnconfirmed = buildCompatibleEvidence("Study B (2025)", "-192.8", null, SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.UNCONFIRMED);

        PublishedEvidenceComparisonAssessment result = engine.assess(left, rightUnconfirmed);

        assertThat(result.classification()).isEqualTo(ComparisonClassification.INSUFFICIENT_DATA);
        assertThat(result.reasons()).extracting(ComparisonReason::code)
                .containsExactly(ComparisonReasonCode.MEASUREMENT_REFERENCE_NOT_CONFIRMED);
        assertThat(result.evaluatedCriteria().measurementReference()).isEqualTo("NOT_CONFIRMED");
    }

    @Test
    @DisplayName("4. Mesmo par e mesmos números com referências comprovadamente distintas: NOT_DIRECTLY_COMPARABLE")
    void shouldClassifyAsNotComparableWhenConfirmedReferencesDiffer() {
        PublishedEvidence left = buildCompatibleEvidence("Study A (2024)", "-150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        PublishedEvidence right = buildCompatibleEvidence("Study B (2025)", "-192.8", "REF_GNSS_02", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);

        PublishedEvidenceComparisonAssessment result = engine.assess(left, right);

        assertThat(result.classification()).isEqualTo(ComparisonClassification.NOT_DIRECTLY_COMPARABLE);
        assertThat(result.reasons()).extracting(ComparisonReason::code)
                .containsExactly(ComparisonReasonCode.MEASUREMENT_REFERENCE_DIFFERENT);
        assertThat(result.evaluatedCriteria().measurementReference()).isEqualTo("DIFFERENT");
    }

    @Test
    @DisplayName("5. Mesmo par e mesmos números com convenções de sinal opostas: NOT_DIRECTLY_COMPARABLE")
    void shouldClassifyAsNotComparableWhenSignConventionsAreOpposite() {
        PublishedEvidence left = buildCompatibleEvidence("Study A (2024)", "-150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        PublishedEvidence right = buildCompatibleEvidence("Study B (2025)", "+150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_POSITIVE, SpatialReferenceStatus.CONFIRMED);

        PublishedEvidenceComparisonAssessment result = engine.assess(left, right);

        assertThat(result.classification()).isEqualTo(ComparisonClassification.NOT_DIRECTLY_COMPARABLE);
        assertThat(result.reasons()).extracting(ComparisonReason::code)
                .containsExactly(ComparisonReasonCode.SIGN_CONVENTION_OPPOSITE);
        assertThat(result.evaluatedCriteria().signConvention()).isEqualTo("OPPOSITE");
    }

    @Test
    @DisplayName("6. Incompatibilidade conhecida + referência ausente: NOT_DIRECTLY_COMPARABLE listando os dois grupos de motivos")
    void shouldIncludeBothIncompatibilityAndInsufficiencyReasons() {
        PublishedEvidence left = buildCompatibleEvidence("Study A (2024)", "-150.4", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        PublishedEvidence rightIncompatibleAndMissingRef = new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                "Study C (2025)",
                "https://example.org/study-c",
                "Section 4",
                "Bom Parto, Maceió/AL — EPSG:4326",
                "Ponto Alvo X",
                "Sentinel-1A",
                "taxa estimada",
                "linha de visada (LOS)",
                "-18.0",
                "mm/ano",
                "2018-01 a 2022-12",
                "Afastamento negativo.",
                "EPSG:4326 sem confirmação de referência local",
                SpatialReferenceStatus.UNCONFIRMED,
                "Limitações registradas.",
                Instant.now(),
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, "-18.0", "mm/ano", "2018-01 a 2022-12", null)),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.ESTIMATED_RATE,
                        MeasurementDirectionCode.LINE_OF_SIGHT,
                        UnitDimensionCode.LENGTH_PER_TIME,
                        "2018-01",
                        "2022-12",
                        PeriodGranularity.YEAR_MONTH,
                        "POINT_ALVO_X",
                        ReportedAreaType.POINT,
                        MetadataConfirmationStatus.CONFIRMED,
                        null,
                        SignConventionStatus.CONFIRMED,
                        SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE
                )
        );

        PublishedEvidenceComparisonAssessment result = engine.assess(left, rightIncompatibleAndMissingRef);

        assertThat(result.classification()).isEqualTo(ComparisonClassification.NOT_DIRECTLY_COMPARABLE);
        assertThat(result.reasons())
                .anyMatch(r -> r.category() == ComparisonReasonCategory.INCOMPATIBILITY
                        && r.code() == ComparisonReasonCode.MEASUREMENT_QUANTITY_DIFFERENT);
        assertThat(result.reasons())
                .anyMatch(r -> r.category() == ComparisonReasonCategory.INCOMPATIBILITY
                        && r.code() == ComparisonReasonCode.UNIT_DIMENSION_DIFFERENT);
        assertThat(result.reasons())
                .anyMatch(r -> r.category() == ComparisonReasonCategory.INSUFFICIENCY
                        && r.code() == ComparisonReasonCode.MEASUREMENT_REFERENCE_NOT_CONFIRMED);
    }

    @Test
    @DisplayName("7. Rejeita avaliação do mesmo registro contra si mesmo")
    void shouldRejectComparingSameEvidenceId() {
        PublishedEvidence same = buildCompatibleEvidence("Study A", "-10.0", "REF_GNSS_01", SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE, SpatialReferenceStatus.CONFIRMED);
        assertThatThrownBy(() -> engine.assess(same, same))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private PublishedEvidence buildCompatibleEvidence(
            String ref,
            String valueText,
            String measurementReferenceId,
            SignConventionPolarity polarity,
            SpatialReferenceStatus refStatus
    ) {
        return new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                ref,
                "https://example.org/" + ref.replace(' ', '-'),
                "Section 3, Table 1",
                "Bom Parto, Maceió/AL — EPSG:4326",
                "Ponto Alvo X",
                "Sentinel-1A DESC",
                "deslocamento acumulado",
                "linha de visada (LOS)",
                valueText,
                "mm",
                "2018-01 a 2022-12",
                "Convenção explícita: " + polarity.name(),
                "Referência comum EPSG:4326 / " + (measurementReferenceId != null ? measurementReferenceId : "não confirmada"),
                refStatus,
                "Limitações registradas pelo estudo.",
                Instant.now(),
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, valueText, "mm", "2018-01 a 2022-12", null)),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.CUMULATIVE_DISPLACEMENT,
                        MeasurementDirectionCode.LINE_OF_SIGHT,
                        UnitDimensionCode.LENGTH,
                        "2018-01",
                        "2022-12",
                        PeriodGranularity.YEAR_MONTH,
                        "POINT_ALVO_X",
                        ReportedAreaType.POINT,
                        MetadataConfirmationStatus.CONFIRMED,
                        measurementReferenceId,
                        SignConventionStatus.CONFIRMED,
                        polarity
                )
        );
    }
}
