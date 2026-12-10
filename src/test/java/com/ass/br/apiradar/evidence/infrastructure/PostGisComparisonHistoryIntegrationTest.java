package com.ass.br.apiradar.evidence.infrastructure;

import com.ass.br.apiradar.shared.infrastructure.security.OrganizationContextResolver;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes integrados contra PostGIS isolado cobrindo V7 (histórico imutável de comparações),
 * auto-save ao exportar PDF, reuso idempotente por execução, proteção contra avaliação desatualizada,
 * reavaliação vinculada e independência dos registros atuais.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DisplayName("V7 — Integração PostGIS do Histórico de Comparações Publicadas e Auto-Save no PDF")
class PostGisComparisonHistoryIntegrationTest {

    @DynamicPropertySource
    static void configureIsolatedPostGis(DynamicPropertyRegistry registry) {
        String pgPort = System.getProperty("ISOLATED_PG_PORT", "15437");
        String pgDb = System.getProperty("ISOLATED_PG_DB", "radar_history_test");
        String pgUser = System.getProperty("ISOLATED_PG_USER", "radar_test");
        String pgPass = System.getProperty("ISOLATED_PG_PASS", "radar_test_isolated");

        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:" + pgPort + "/" + pgDb);
        registry.add("spring.datasource.username", () -> pgUser);
        registry.add("spring.datasource.password", () -> pgPass);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.schemas", () -> "radar");
        registry.add("spring.flyway.default-schema", () -> "radar");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "radar");
        registry.add("radar.security.allow-demo-tenant", () -> "true");
        registry.add("radar.legacy.enabled", () -> "false");
        registry.add("radar.processing.hyp3.execution-enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private final List<UUID> createdEvidences = new ArrayList<>();
    private final List<UUID> createdAnalyses = new ArrayList<>();

    @AfterEach
    void cleanup() {
        transactionTemplate.executeWithoutResult(status -> {
            List<UUID> reversed = new ArrayList<>(createdAnalyses);
            Collections.reverse(reversed);
            for (UUID analysisId : reversed) {
                jdbcTemplate.update(
                        "DELETE FROM radar.published_evidence_comparison_analyses WHERE id = ?",
                        analysisId
                );
            }
            for (UUID evId : createdEvidences) {
                jdbcTemplate.update("DELETE FROM radar.published_evidence_observations WHERE published_evidence_id = ?", evId);
                jdbcTemplate.update("DELETE FROM radar.published_evidences WHERE id = ?", evId);
            }
        });
        createdAnalyses.clear();
        createdEvidences.clear();
    }

    @Test
    @DisplayName("1. Valida Flyway V1–V7 e garante ausência de armazenamento binário de PDF no banco")
    void shouldApplyFlywayV7WithoutBinaryPdfColumn() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5", "6", "7");

        List<String> byteaCols = jdbcTemplate.queryForList(
                """
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'radar'
                  AND table_name = 'published_evidence_comparison_analyses'
                  AND data_type = 'bytea'
                """,
                String.class
        );
        assertThat(byteaCols).isEmpty();
    }

    @Test
    @DisplayName("2. Auto-save ao exportar PDF reutiliza a mesma execução sem duplicar e nova avaliação cria outra entrada")
    void shouldAutoSaveOnPdfExportAndReuseSameExecutionWithoutDuplicating() throws Exception {
        UUID limaId = registerEvidence(bomPartoLimaPayload());
        UUID vassilevaId = registerEvidence(bomPartoVassilevaPayload());

        JsonNode assessment1 = assessPair(limaId, vassilevaId);
        String fingerprint1 = assessment1.get("assessmentFingerprint").asText();
        String execKey1 = assessment1.get("evaluationExecutionKey").asText();
        assertThat(assessment1.get("evaluatedAt").asText()).isNotBlank();

        MvcResult pdf1 = mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "evidenceIds", List.of(limaId, vassilevaId),
                                "expectedAssessmentFingerprint", fingerprint1,
                                "evaluationExecutionKey", execKey1
                        ))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().exists("X-Radar-Analysis-Id"))
                .andReturn();

        UUID savedAnalysisId = UUID.fromString(pdf1.getResponse().getHeader("X-Radar-Analysis-Id"));
        createdAnalyses.add(savedAnalysisId);

        String pdf1Text = new String(pdf1.getResponse().getContentAsByteArray(), StandardCharsets.US_ASCII);
        assertThat(pdf1Text).startsWith("%PDF-1.4\n");
        assertThat(pdf1Text).contains("Data da an\\341lise:");

        // Repetir exportação ou salvar explicitamente com a mesma executionKey reutiliza a mesma entrada
        MvcResult pdf2 = mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "evidenceIds", List.of(limaId, vassilevaId),
                                "expectedAssessmentFingerprint", fingerprint1,
                                "evaluationExecutionKey", execKey1
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(UUID.fromString(pdf2.getResponse().getHeader("X-Radar-Analysis-Id"))).isEqualTo(savedAnalysisId);

        mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", limaId,
                                "rightEvidenceId", vassilevaId,
                                "expectedAssessmentFingerprint", fingerprint1,
                                "evaluationExecutionKey", execKey1
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedAnalysisId.toString()));

        Integer countSameExec = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM radar.published_evidence_comparison_analyses WHERE evaluation_execution_key = ?",
                Integer.class,
                execKey1
        );
        assertThat(countSameExec).isEqualTo(1);

        // Nova avaliação explícita gera nova evaluationExecutionKey e pode criar outra entrada
        JsonNode assessment2 = assessPair(limaId, vassilevaId);
        String execKey2 = assessment2.get("evaluationExecutionKey").asText();
        assertThat(execKey2).isNotEqualTo(execKey1);

        MvcResult createdSecond = mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", limaId,
                                "rightEvidenceId", vassilevaId,
                                "expectedAssessmentFingerprint", assessment2.get("assessmentFingerprint").asText(),
                                "evaluationExecutionKey", execKey2
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID secondAnalysisId = UUID.fromString(
                objectMapper.readTree(createdSecond.getResponse().getContentAsString()).get("id").asText()
        );
        createdAnalyses.add(secondAnalysisId);
        assertThat(secondAnalysisId).isNotEqualTo(savedAnalysisId);
    }

    @Test
    @DisplayName("3. Rejeita veredito enviado pelo cliente e bloqueia salvamento/exportação de avaliação desatualizada (409)")
    void shouldRejectClientVerdictAndBlockStaleSaveOrExport() throws Exception {
        UUID synthA = registerEvidence(syntheticEvidencePayload("Estudo Sintético A", "-120,0", "GNSS-MCZ-01", "CONFIRMED"));
        UUID synthB = registerEvidence(syntheticEvidencePayload("Estudo Sintético B", "-185,5", "GNSS-MCZ-01", "CONFIRMED"));

        JsonNode assessed = assessPair(synthA, synthB);
        String oldFingerprint = assessed.get("assessmentFingerprint").asText();
        String execKey = assessed.get("evaluationExecutionKey").asText();

        // Cliente tenta injetar classification no payload de salvamento
        mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", synthA,
                                "rightEvidenceId", synthB,
                                "expectedAssessmentFingerprint", oldFingerprint,
                                "classification", "NOT_DIRECTLY_COMPARABLE"
                        ))))
                .andExpect(status().isBadRequest());

        // Altera apenas a referência comum nos dados atuais após a avaliação em tela
        transactionTemplate.executeWithoutResult(status -> jdbcTemplate.update(
                """
                UPDATE radar.published_evidences
                SET measurement_reference_id = NULL, spatial_reference_status = 'UNCONFIRMED'
                WHERE id = ?
                """,
                synthB
        ));

        mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", synthA,
                                "rightEvidenceId", synthB,
                                "expectedAssessmentFingerprint", oldFingerprint,
                                "evaluationExecutionKey", execKey
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR_STALE_COMPARISON_ASSESSMENT"));

        mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "evidenceIds", List.of(synthA, synthB),
                                "expectedAssessmentFingerprint", oldFingerprint,
                                "evaluationExecutionKey", execKey
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR_STALE_COMPARISON_ASSESSMENT"));

        Integer countCreated = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM radar.published_evidence_comparison_analyses WHERE evaluation_execution_key = ?",
                Integer.class,
                execKey
        );
        assertThat(countCreated).isZero();
    }

    @Test
    @DisplayName("4. Reemissão preserva snapshot original após alteração/exclusão atual; Reavaliar cria nova entrada vinculada")
    void shouldPreserveSavedPdfAndCreateLinkedEntryOnReEvaluateAndHandleMissingEvidence() throws Exception {
        UUID synthA = registerEvidence(syntheticEvidencePayload("Estudo Sintético A", "-120,0", "GNSS-MCZ-01", "CONFIRMED"));
        UUID synthB = registerEvidence(syntheticEvidencePayload("Estudo Sintético B", "-185,5", "GNSS-MCZ-01", "CONFIRMED"));

        JsonNode assessed = assessPair(synthA, synthB);
        MvcResult savedRes = mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", synthA,
                                "rightEvidenceId", synthB,
                                "expectedAssessmentFingerprint", assessed.get("assessmentFingerprint").asText(),
                                "evaluationExecutionKey", assessed.get("evaluationExecutionKey").asText()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classification").value("COMPARABLE_UNDER_RECORDED_CONDITIONS"))
                .andReturn();

        JsonNode savedJson = objectMapper.readTree(savedRes.getResponse().getContentAsString());
        UUID originalId = UUID.fromString(savedJson.get("id").asText());
        createdAnalyses.add(originalId);
        String originalAnalyzedAt = savedJson.get("analyzedAt").asText();

        // Altera apenas a referência comum de synthB nos dados atuais
        transactionTemplate.executeWithoutResult(status -> jdbcTemplate.update(
                """
                UPDATE radar.published_evidences
                SET measurement_reference_id = NULL, spatial_reference_status = 'UNCONFIRMED', spatial_reference = 'não confirmada'
                WHERE id = ?
                """,
                synthB
        ));

        // Baixar PDF pelo histórico preserva integralmente o snapshot antigo
        MvcResult reissuedPdf = mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}/pdf", originalId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();
        String reissuedPdfAscii = new String(reissuedPdf.getResponse().getContentAsByteArray(), StandardCharsets.US_ASCII);
        assertThat(reissuedPdfAscii).contains("Compar\\341vel sob as condi\\347\\365es registradas");
        assertThat(reissuedPdfAscii).contains("Refer\\352ncia confirmada \\(GNSS-MCZ-01\\)");

        // Reavaliar cria nova entrada vinculada sem sobrescrever a original
        MvcResult reEvalRes = mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses/{id}/re-evaluate", originalId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.previousAnalysisId").value(originalId.toString()))
                .andExpect(jsonPath("$.classification").value("INSUFFICIENT_DATA"))
                .andReturn();
        UUID reEvalId = UUID.fromString(
                objectMapper.readTree(reEvalRes.getResponse().getContentAsString()).get("id").asText()
        );
        createdAnalyses.add(reEvalId);

        mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}", originalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analyzedAt").value(originalAnalyzedAt))
                .andExpect(jsonPath("$.classification").value("COMPARABLE_UNDER_RECORDED_CONDITIONS"));

        // Excluir synthB do banco atual: detalhe e PDF antigos continuam acessíveis, enquanto Reavaliar explica a ausência
        transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.update("DELETE FROM radar.published_evidence_observations WHERE published_evidence_id = ?", synthB);
            jdbcTemplate.update("DELETE FROM radar.published_evidences WHERE id = ?", synthB);
        });

        mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}", originalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leftEvidenceAvailable").value(true))
                .andExpect(jsonPath("$.rightEvidenceAvailable").value(false))
                .andExpect(jsonPath("$.classification").value("COMPARABLE_UNDER_RECORDED_CONDITIONS"));

        mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}/pdf", originalId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE));

        mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses/{id}/re-evaluate", originalId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("A análise salva continua acessível no histórico")));
    }

    @Test
    @DisplayName("5. Isolamento multi-tenant no histórico e bloqueio sem autenticação quando allowDemoTenant=false")
    void shouldIsolateHistoryByOrganizationAndRejectSharedAccessWhenDemoDisabled() throws Exception {
        UUID tenantA = UUID.fromString("11111111-aaaa-1111-aaaa-111111111111");
        UUID tenantB = UUID.fromString("22222222-bbbb-2222-bbbb-222222222222");

        UUID limaId = registerEvidence(bomPartoLimaPayload());
        UUID vassilevaId = registerEvidence(bomPartoVassilevaPayload());
        JsonNode assessed = assessPair(limaId, vassilevaId);

        MvcResult savedTenantA = mockMvc.perform(post("/api/v1/published-evidences/comparison-analyses")
                        .header("X-Organization-Id", tenantA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", limaId,
                                "rightEvidenceId", vassilevaId,
                                "expectedAssessmentFingerprint", assessed.get("assessmentFingerprint").asText(),
                                "evaluationExecutionKey", assessed.get("evaluationExecutionKey").asText()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID analysisIdA = UUID.fromString(
                objectMapper.readTree(savedTenantA.getResponse().getContentAsString()).get("id").asText()
        );
        createdAnalyses.add(analysisIdA);

        mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}", analysisIdA)
                        .header("X-Organization-Id", tenantB.toString()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/published-evidences/comparison-analyses/{id}/pdf", analysisIdA)
                        .header("X-Organization-Id", tenantB.toString()))
                .andExpect(status().isNotFound());

        OrganizationContextResolver strictResolver = new OrganizationContextResolver(
                false,
                "d3b07384-d113-40a2-9721-a53b2169b821"
        );
        assertThatThrownBy(() -> strictResolver.resolveOrganizationId(null))
                .isInstanceOf(OrganizationContextResolver.UnauthorizedTenantAccessException.class);
        assertThatThrownBy(() -> strictResolver.resolveOrganizationId(tenantA))
                .isInstanceOf(OrganizationContextResolver.UnauthorizedTenantAccessException.class);
    }

    private UUID registerEvidence(String payloadJson) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/published-evidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadJson))
                .andExpect(status().isCreated())
                .andReturn();
        UUID id = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
        createdEvidences.add(id);
        return id;
    }

    private JsonNode assessPair(UUID leftId, UUID rightId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/published-evidences/comparison-assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "leftEvidenceId", leftId,
                                "rightEvidenceId", rightId
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private static String bomPartoLimaPayload() {
        return """
                {
                  "bibliographicReference": "Lima et al. (2025)",
                  "sourceUrl": "https://www.mdpi.com/2072-4292/17/24/3974#sec4",
                  "sourceLocation": "§4.1 e Figuras 9–10",
                  "spatialScopeText": "Bom Parto, Maceió/AL",
                  "reportedPointOrArea": "Bom Parto, área A1, Maceió",
                  "sensorPlatform": "Sentinel-1A, órbita descendente",
                  "quantityMeasured": "deslocamento acumulado",
                  "measurementDirection": "linha de visada (LOS)",
                  "reportedValueSummary": "−201,2 mm acumulados",
                  "unit": "mm",
                  "observationPeriod": "2016–2024",
                  "signConvention": "Sinal negativo indica movimento em direção ao satélite na linha de visada.",
                  "spatialReference": "não confirmada nesta ficha",
                  "spatialReferenceStatus": "UNCONFIRMED",
                  "observationsAndLimitations": "Evidência externa publicada.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "−201,2",
                      "unit": "mm",
                      "periodText": "2016–2024",
                      "notes": "Área A1."
                    }
                  ],
                  "measurementQuantityCode": "CUMULATIVE_DISPLACEMENT",
                  "measurementDirectionCode": "LINE_OF_SIGHT",
                  "unitDimensionCode": "LENGTH",
                  "periodStartIso": "2016",
                  "periodEndIso": "2024",
                  "periodGranularity": "YEAR",
                  "reportedAreaCode": "BOM_PARTO_A1",
                  "reportedAreaType": "AREA",
                  "reportedAreaConfirmationStatus": "PARTIALLY_DESCRIBED",
                  "signConventionStatus": "CONFIRMED",
                  "signConventionPolarity": "AWAY_FROM_SENSOR_POSITIVE"
                }
                """;
    }

    private static String bomPartoVassilevaPayload() {
        return """
                {
                  "bibliographicReference": "Vassileva et al. (2021)",
                  "sourceUrl": "https://doi.org/10.1038/s41598-021-87033-0",
                  "sourceLocation": "Resultados e Figuras 2 e 6",
                  "spatialScopeText": "Bom Parto e Levada, Maceió/AL",
                  "reportedPointOrArea": "área do ponto 2; afeta partes de Bom Parto e Levada",
                  "quantityMeasured": "taxa estimada",
                  "measurementDirection": "projeção vertical estimada a partir da LOS",
                  "reportedValueSummary": "aproximadamente 4 cm/ano para baixo até o início de 2020; aproximadamente 1 cm/ano depois",
                  "unit": "cm/ano",
                  "observationPeriod": "março de 2015 a novembro de 2020",
                  "signConvention": "Descrever para baixo conforme o artigo.",
                  "spatialReference": "não confirmada nesta ficha",
                  "spatialReferenceStatus": "UNCONFIRMED",
                  "observationsAndLimitations": "Evidência externa publicada.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "aproximadamente 4 para baixo",
                      "unit": "cm/ano",
                      "periodText": "março de 2015 a início de 2020"
                    }
                  ],
                  "measurementQuantityCode": "ESTIMATED_RATE",
                  "measurementDirectionCode": "PROJECTED_SURFACE_COMPONENT",
                  "unitDimensionCode": "LENGTH_PER_TIME",
                  "periodStartIso": "2015-03",
                  "periodEndIso": "2020-11",
                  "periodGranularity": "YEAR_MONTH",
                  "reportedAreaCode": "BOM_PARTO_LEVADA_P2",
                  "reportedAreaType": "AREA",
                  "reportedAreaConfirmationStatus": "PARTIALLY_DESCRIBED",
                  "signConventionStatus": "QUALITATIVE_ONLY",
                  "signConventionPolarity": "UNSPECIFIED"
                }
                """;
    }

    private static String syntheticEvidencePayload(
            String bibRef,
            String valueText,
            String measurementRefId,
            String refStatus
    ) {
        String refField = measurementRefId == null ? "null" : "\"" + measurementRefId + "\"";
        String spatialRefText = "CONFIRMED".equals(refStatus)
                ? "Referência confirmada (" + measurementRefId + ")"
                : "não confirmada";
        return """
                {
                  "bibliographicReference": "%s",
                  "sourceUrl": "https://example.org/synthetic",
                  "sourceLocation": "Seção 1",
                  "spatialScopeText": "Área Sintética P1, Maceió/AL",
                  "reportedPointOrArea": "Ponto P1-SYNTH",
                  "sensorPlatform": "Sentinel-1A",
                  "quantityMeasured": "deslocamento acumulado",
                  "measurementDirection": "linha de visada (LOS)",
                  "reportedValueSummary": "%s mm acumulados",
                  "unit": "mm",
                  "observationPeriod": "2019-01 a 2023-06",
                  "signConvention": "Negativo indica afastamento do satélite.",
                  "spatialReference": "%s",
                  "spatialReferenceStatus": "%s",
                  "observationsAndLimitations": "Registro sintético de controle.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "%s",
                      "unit": "mm",
                      "periodText": "2019-01 a 2023-06"
                    }
                  ],
                  "measurementQuantityCode": "CUMULATIVE_DISPLACEMENT",
                  "measurementDirectionCode": "LINE_OF_SIGHT",
                  "unitDimensionCode": "LENGTH",
                  "periodStartIso": "2019-01",
                  "periodEndIso": "2023-06",
                  "periodGranularity": "YEAR_MONTH",
                  "reportedAreaCode": "POINT_P1_SYNTH",
                  "reportedAreaType": "POINT",
                  "reportedAreaConfirmationStatus": "CONFIRMED",
                  "measurementReferenceId": %s,
                  "signConventionStatus": "CONFIRMED",
                  "signConventionPolarity": "AWAY_FROM_SENSOR_NEGATIVE"
                }
                """.formatted(bibRef, valueText, spatialRefText, refStatus, valueText, refField);
    }
}
