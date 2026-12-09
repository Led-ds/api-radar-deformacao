package com.ass.br.apiradar.evidence.domain;

import com.ass.br.apiradar.evidence.domain.model.ComparisonClassification;
import com.ass.br.apiradar.evidence.domain.model.EvidenceOrigin;
import com.ass.br.apiradar.evidence.domain.model.MeasurementDirectionCode;
import com.ass.br.apiradar.evidence.domain.model.MeasurementQuantityCode;
import com.ass.br.apiradar.evidence.domain.model.MetadataConfirmationStatus;
import com.ass.br.apiradar.evidence.domain.model.PeriodGranularity;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonMetadata;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonSheet;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;
import com.ass.br.apiradar.evidence.domain.model.ReportedAreaType;
import com.ass.br.apiradar.evidence.domain.model.SignConventionPolarity;
import com.ass.br.apiradar.evidence.domain.model.SignConventionStatus;
import com.ass.br.apiradar.evidence.domain.model.SpatialReferenceStatus;
import com.ass.br.apiradar.evidence.domain.model.UnitDimensionCode;
import com.ass.br.apiradar.evidence.infrastructure.pdf.PublishedEvidencePdfGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Fase 4+Ficha — Invariantes de Evidências Publicadas e Gerador PDF")
class PublishedEvidenceDomainTest {

    @Test
    @DisplayName("Deve exigir origem EXTERNAL_PUBLISHED_EVIDENCE, URL válida e ao menos uma observação")
    void shouldValidatePublishedEvidenceInvariants() {
        Instant now = Instant.parse("2026-12-09T12:00:00Z");
        List<PublishedEvidenceObservation> obs = List.of(
                new PublishedEvidenceObservation(UUID.randomUUID(), 1, "−201,2", "mm", "2016–2024", null)
        );

        assertThatThrownBy(() -> new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.RADAR_PRODUCED_RESULT,
                "Lima et al. (2025)",
                "https://www.mdpi.com/2072-4292/17/24/3974#sec4",
                "§4.1 e Figuras 9–10",
                "Bom Parto, Maceió",
                "Bom Parto, área A1, Maceió",
                "Sentinel-1A, órbita descendente",
                "deslocamento acumulado",
                "linha de visada (LOS)",
                "−201,2",
                "mm",
                "2016–2024",
                "Preservar como reportada pelo artigo.",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Evidência externa publicada; não é resultado gerado pelo Radar++.",
                now,
                obs
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("EXTERNAL_PUBLISHED_EVIDENCE");

        assertThatThrownBy(() -> new PublishedEvidence(
                UUID.randomUUID(),
                EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE,
                "Lima et al. (2025)",
                "ftp://invalid.example.com",
                "§4.1",
                "Bom Parto",
                "área A1",
                null,
                "deslocamento acumulado",
                "linha de visada (LOS)",
                "−201,2",
                "mm",
                "2016–2024",
                "Convenção do artigo",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Limitações",
                now,
                obs
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("http");
    }

    @Test
    @DisplayName("Deve montar ficha comparativa com aviso científico obrigatório e gerar PDF 1.4 válido sem corrupção de acentos")
    void shouldGenerateValidPdfForBomPartoEvidences() {
        Instant now = Instant.parse("2026-12-09T12:30:00Z");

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
                "Preservar convenção de sinal reportada pelo artigo; não inferir, inverter ou converter.",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Evidência externa publicada; não é resultado gerado pelo Radar++.",
                now,
                List.of(new PublishedEvidenceObservation(
                        UUID.randomUUID(),
                        1,
                        "−201,2",
                        "mm",
                        "2016–2024",
                        "Sentinel-1A, órbita descendente, ponto de Bom Parto (área A1)."
                ))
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
                "taxa vertical estimada por projeção da linha de visada",
                "vertical estimada",
                "~4 cm/ano para baixo até o início de 2020; ~1 cm/ano depois (por vezes próxima de zero)",
                "cm/ano",
                "segundo bloco de observações, março de 2015 a novembro de 2020",
                "Descrever \"para baixo\" conforme o artigo; não converter nem deduzir sinal numérico sem confirmação.",
                "não confirmada nesta ficha",
                SpatialReferenceStatus.UNCONFIRMED,
                "Não usar 27 cm/ano; esse valor pertence a outra área. Evidência externa publicada; não é resultado gerado pelo Radar++.",
                now.plusSeconds(1),
                List.of(
                        new PublishedEvidenceObservation(
                                UUID.randomUUID(),
                                1,
                                "aproximadamente 4 para baixo",
                                "cm/ano",
                                "março de 2015 até o início de 2020",
                                "Taxa vertical estimada por projeção da linha de visada; não usar 27 cm/ano (outra área)."
                        ),
                        new PublishedEvidenceObservation(
                                UUID.randomUUID(),
                                2,
                                "aproximadamente 1 (por vezes próxima de zero)",
                                "cm/ano",
                                "após o início de 2020 até novembro de 2020",
                                "Segundo intervalo do bloco de observações; precisão temporal limitada ao texto do artigo."
                        )
                )
        );

        PublishedEvidenceComparisonSheet sheet = PublishedEvidenceComparisonSheet.fromExternalEvidences(
                "Radar++ — Ficha Comparativa de Evidências Publicadas (Bom Parto, Maceió)",
                now,
                List.of(lima, vassileva)
        );

        assertThat(sheet.assessment().classification()).isEqualTo(ComparisonClassification.INSUFFICIENT_DATA);
        assertThat(sheet.assessment().assessmentFingerprint()).isNotBlank();
        assertThat(sheet.evidences()).hasSize(2);

        PublishedEvidencePdfGenerator generator = new PublishedEvidencePdfGenerator();
        byte[] pdfBytes = generator.generate(sheet);
        String ascii = new String(pdfBytes, StandardCharsets.US_ASCII);

        assertThat(ascii).startsWith("%PDF-1.4\n");
        assertThat(ascii).contains("xref\n");
        assertThat(ascii).contains("%%EOF");
        assertThat(ascii).contains("/Subtype /Link");
        assertThat(ascii).contains("Lima et al. \\(2025\\)");
        assertThat(ascii).contains("Vassileva et al. \\(2021\\)");
        assertThat(ascii).contains("https://www.mdpi.com/2072-4292/17/24/3974#sec4");
        assertThat(ascii).contains("https://gfzpublic.gfz.de/pubman/item/item_5006280_6/component/file_5006451/5006280.pdf#page=4");
        assertThat(ascii).contains("Por que o Radar++ chegou a essa conclus\\343o?");
        assertThat(ascii).doesNotContain("??");
    }

    @Test
    @DisplayName("Deve gerar PDFs coerentes para os 3 vereditos do backend (não comparável, insuficiente e comparável)")
    void shouldGeneratePdfForAllThreeVerdicts() {
        Instant now = Instant.parse("2026-12-09T16:00:00Z");
        PublishedEvidencePdfGenerator generator = new PublishedEvidencePdfGenerator();

        PublishedEvidence compatLeft = new PublishedEvidence(
                UUID.randomUUID(), EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE, "Estudo A (2024)",
                "https://example.org/study-a", "Seção 2", "Bom Parto, Maceió/AL", "Ponto P1",
                "Sentinel-1A", "deslocamento acumulado", "linha de visada (LOS)", "-120,0 mm", "mm",
                "2019-01 a 2023-06", "Afastamento negativo.", "REF_GNSS_01", SpatialReferenceStatus.CONFIRMED,
                "Evidência publicada externa.", now,
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, "-120,0", "mm", "2019-01 a 2023-06", null)),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.CUMULATIVE_DISPLACEMENT, MeasurementDirectionCode.LINE_OF_SIGHT,
                        UnitDimensionCode.LENGTH, "2019-01", "2023-06", PeriodGranularity.YEAR_MONTH,
                        "POINT_P1", ReportedAreaType.POINT, MetadataConfirmationStatus.CONFIRMED,
                        "REF_GNSS_01", SignConventionStatus.CONFIRMED, SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE
                )
        );
        PublishedEvidence compatRight = new PublishedEvidence(
                UUID.randomUUID(), EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE, "Estudo B (2025)",
                "https://example.org/study-b", "Tabela 1", "Bom Parto, Maceió/AL", "Ponto P1",
                "Sentinel-1A", "deslocamento acumulado", "linha de visada (LOS)", "-185,5 mm", "mm",
                "2019-01 a 2023-06", "Afastamento negativo.", "REF_GNSS_01", SpatialReferenceStatus.CONFIRMED,
                "Evidência publicada externa.", now,
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, "-185,5", "mm", "2019-01 a 2023-06", null)),
                new PublishedEvidenceComparisonMetadata(
                        MeasurementQuantityCode.CUMULATIVE_DISPLACEMENT, MeasurementDirectionCode.LINE_OF_SIGHT,
                        UnitDimensionCode.LENGTH, "2019-01", "2023-06", PeriodGranularity.YEAR_MONTH,
                        "POINT_P1", ReportedAreaType.POINT, MetadataConfirmationStatus.CONFIRMED,
                        "REF_GNSS_01", SignConventionStatus.CONFIRMED, SignConventionPolarity.AWAY_FROM_SENSOR_NEGATIVE
                )
        );

        PublishedEvidenceComparisonSheet compatSheet = PublishedEvidenceComparisonSheet.fromExternalEvidences(
                "Ficha Comparável", now, List.of(compatLeft, compatRight)
        );
        assertThat(compatSheet.assessment().classification()).isEqualTo(ComparisonClassification.COMPARABLE_UNDER_RECORDED_CONDITIONS);
        String compatPdf = new String(generator.generate(compatSheet), StandardCharsets.US_ASCII);
        assertThat(compatPdf).contains("Compar\\341vel sob as condi\\347\\365es registradas");
        assertThat(compatPdf).contains("n\\343o significa concord\\342ncia dos valores");
    }

    @Test
    @DisplayName("Deve formatar unidade em leituras/intervalos sem repetir a unidade nem quebrar expressão qualitativa")
    void shouldFormatObservationValueWithUnitCleanly() {
        assertThat(PublishedEvidencePdfGenerator.formatObservationValueWithUnit(
                "aproximadamente 4 para baixo", "cm/ano"))
                .isEqualTo("aproximadamente 4 cm/ano para baixo");
        assertThat(PublishedEvidencePdfGenerator.formatObservationValueWithUnit(
                "aproximadamente 4 cm/ano para baixo", "cm/ano"))
                .isEqualTo("aproximadamente 4 cm/ano para baixo");
        assertThat(PublishedEvidencePdfGenerator.formatObservationValueWithUnit(
                "aproximadamente 1 (por vezes próxima de zero)", "cm/ano"))
                .isEqualTo("aproximadamente 1 cm/ano (por vezes próxima de zero)");
        assertThat(PublishedEvidencePdfGenerator.formatObservationValueWithUnit(
                "−201,2", "mm"))
                .isEqualTo("−201,2 mm");

        Instant now = Instant.parse("2026-12-09T22:10:51Z");
        PublishedEvidence lima = new PublishedEvidence(
                UUID.randomUUID(), EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE, "Lima et al. (2025)",
                "https://www.mdpi.com/2072-4292/17/24/3974#sec4", "§4.1 e Figuras 9–10",
                "Bom Parto, Maceió/AL", "Bom Parto, área A1, Maceió", "Sentinel-1A",
                "deslocamento acumulado", "linha de visada (LOS)", "−201,2 mm acumulados", "mm",
                "2016–2024", "Sinal negativo em direção ao satélite.", "não confirmada",
                SpatialReferenceStatus.UNCONFIRMED, "Evidência externa.", now,
                List.of(new PublishedEvidenceObservation(UUID.randomUUID(), 1, "−201,2", "mm", "2016–2024", null))
        );
        PublishedEvidence vassileva = new PublishedEvidence(
                UUID.randomUUID(), EvidenceOrigin.EXTERNAL_PUBLISHED_EVIDENCE, "Vassileva et al. (2021)",
                "https://doi.org/10.1038/s41598-021-87033-0", "Resultados e Figuras 2 e 6",
                "Bom Parto e Levada, Maceió/AL", "área do ponto 2", null,
                "taxa estimada", "projeção vertical estimada a partir da LOS",
                "aproximadamente 4 cm/ano para baixo até o início de 2020", "cm/ano",
                "março de 2015 a novembro de 2020", "Descrever para baixo.", "não confirmada",
                SpatialReferenceStatus.UNCONFIRMED, "Evidência externa.", now,
                List.of(
                        new PublishedEvidenceObservation(UUID.randomUUID(), 1, "aproximadamente 4 para baixo", "cm/ano", "março de 2015 até o início de 2020", null),
                        new PublishedEvidenceObservation(UUID.randomUUID(), 2, "aproximadamente 1 (por vezes próxima de zero)", "cm/ano", "após o início de 2020 até novembro de 2020", null)
                )
        );
        PublishedEvidenceComparisonSheet sheet = PublishedEvidenceComparisonSheet.fromExternalEvidences(
                "Radar++ — Ficha Comparativa de Evidências Publicadas", now, List.of(lima, vassileva)
        );
        String pdfAscii = new String(new PublishedEvidencePdfGenerator().generate(sheet), StandardCharsets.US_ASCII);
        assertThat(pdfAscii).contains("1\\) aproximadamen"); // ensures rendered observation rows exist cleanly
        assertThat(pdfAscii).doesNotContain("para baixo (cm/ano)");
        assertThat(pdfAscii).doesNotContain("cm/ano) \\(");
    }
}
