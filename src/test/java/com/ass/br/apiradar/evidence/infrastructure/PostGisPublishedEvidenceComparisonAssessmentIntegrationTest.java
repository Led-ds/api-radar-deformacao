package com.ass.br.apiradar.evidence.infrastructure;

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
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes integrados contra PostGIS isolado validando Flyway V1–V6,
 * persistência dos metadados estruturados e derivação do veredito no endpoint
 * POST /api/v1/published-evidences/comparison-assessments.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DisplayName("V6 — Motor de Comparação de Evidências Publicadas em PostGIS Isolado")
class PostGisPublishedEvidenceComparisonAssessmentIntegrationTest {

    @DynamicPropertySource
    static void configureIsolatedPostGis(DynamicPropertyRegistry registry) {
        String pgPort = System.getProperty("ISOLATED_PG_PORT", "15436");
        String pgDb = System.getProperty("ISOLATED_PG_DB", "radar_comparison_engine_test");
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

    private final List<UUID> createdIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        transactionTemplate.executeWithoutResult(status -> createdIds.forEach(id -> {
            jdbcTemplate.update("DELETE FROM radar.published_evidence_observations WHERE published_evidence_id = ?", id);
            jdbcTemplate.update("DELETE FROM radar.published_evidences WHERE id = ?", id);
        }));
        createdIds.clear();
    }

    @Test
    @DisplayName("1. Confirma Flyway V1–V6 aplicadas no PostGIS isolado e rejeição de veredito enviado pelo cliente")
    void shouldVerifyFlywayV6AndRejectClientSuppliedClassification() throws Exception {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5", "6");

        String forgedPayload = """
                {
                  "leftEvidenceId": "11111111-1111-1111-1111-111111111111",
                  "rightEvidenceId": "22222222-2222-2222-2222-222222222222",
                  "classification": "COMPARABLE_UNDER_RECORDED_CONDITIONS",
                  "reasons": []
                }
                """;

        mockMvc.perform(post("/api/v1/published-evidences/comparison-assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forgedPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("2. Caso Bom Parto (Lima 2025 × Vassileva 2021): backend calcula NOT_DIRECTLY_COMPARABLE a partir do banco isolado")
    void shouldAssessBomPartoPairFromPersistedRecords() throws Exception {
        UUID limaId = registerEvidence("""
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
                  "signConvention": "Preservar como reportada pelo artigo; não inferir, inverter ou converter.",
                  "spatialReference": "não confirmada nesta ficha",
                  "spatialReferenceStatus": "UNCONFIRMED",
                  "observationsAndLimitations": "Evidência externa publicada; não é resultado gerado pelo Radar++.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "−201,2",
                      "unit": "mm",
                      "periodText": "2016–2024",
                      "notes": "Ponto de Bom Parto, área A1, Sentinel-1A em órbita descendente."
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
                  "signConventionStatus": "UNCONFIRMED",
                  "signConventionPolarity": "UNSPECIFIED"
                }
                """);

        UUID vassilevaId = registerEvidence("""
                {
                  "bibliographicReference": "Vassileva et al. (2021)",
                  "sourceUrl": "https://gfzpublic.gfz.de/pubman/item/item_5006280_6/component/file_5006451/5006280.pdf#page=4",
                  "sourceLocation": "resultados e Figuras 2 e 6",
                  "spatialScopeText": "Bom Parto e Levada, Maceió/AL",
                  "reportedPointOrArea": "área do ponto 2; afeta partes de Bom Parto e Levada",
                  "quantityMeasured": "taxa estimada por projeção da linha de visada",
                  "measurementDirection": "componente projetado estimado",
                  "reportedValueSummary": "aproximadamente 4 cm/ano para baixo até o início de 2020; aproximadamente 1 cm/ano depois, por vezes próxima de zero",
                  "unit": "cm/ano",
                  "observationPeriod": "segundo bloco de observações, março de 2015 a novembro de 2020",
                  "signConvention": "Descrever 'para baixo' conforme o artigo; não converter nem deduzir sinal numérico sem confirmação.",
                  "spatialReference": "não confirmada nesta ficha",
                  "spatialReferenceStatus": "UNCONFIRMED",
                  "observationsAndLimitations": "Não usar 27 cm/ano; esse valor pertence a outra área. Evidência externa publicada; não é resultado gerado pelo Radar++.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "aproximadamente 4 para baixo",
                      "unit": "cm/ano",
                      "periodText": "março de 2015 até o início de 2020",
                      "notes": "Taxa estimada por projeção da linha de visada; não usar 27 cm/ano (outra área)."
                    },
                    {
                      "displayOrder": 2,
                      "valueText": "aproximadamente 1 (por vezes próxima de zero)",
                      "unit": "cm/ano",
                      "periodText": "após o início de 2020 até novembro de 2020",
                      "notes": "Segundo intervalo reportado sem precisão temporal além da disponível no artigo."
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
                """);

        MvcResult result = mockMvc.perform(post("/api/v1/published-evidences/comparison-assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leftEvidenceId", limaId,
                                "rightEvidenceId", vassilevaId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ruleVersion").value("published-evidence-comparison/v1"))
                .andExpect(jsonPath("$.classification").value("NOT_DIRECTLY_COMPARABLE"))
                .andExpect(jsonPath("$.evaluatedCriteria.measurementQuantity").value("DIFFERENT"))
                .andExpect(jsonPath("$.evaluatedCriteria.measurementDirection").value("DIFFERENT"))
                .andExpect(jsonPath("$.evaluatedCriteria.unitDimension").value("DIFFERENT"))
                .andExpect(jsonPath("$.evaluatedCriteria.reportedArea").value("NOT_CONFIRMED"))
                .andExpect(jsonPath("$.evaluatedCriteria.measurementReference").value("NOT_CONFIRMED"))
                .andReturn();

        String rawJson = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        System.out.println("BOM_PARTO_ASSESSMENT_JSON=" + rawJson);

        JsonNode tree = objectMapper.readTree(rawJson);
        assertThat(tree.get("leftEvidence").get("originalMeasurements").get(0).get("valueText").asText()).isEqualTo("−201,2");
        assertThat(tree.get("rightEvidence").get("originalMeasurements").size()).isEqualTo(2);
    }

    @Test
    @DisplayName("3. Teste-chave: mesmos números e mudança isolada de metadados altera o veredito entre COMPARABLE, INSUFFICIENT_DATA e NOT_DIRECTLY_COMPARABLE")
    void shouldChangeVerdictDeterministicallyWhenOnlyContextMetadataChanges() throws Exception {
        UUID leftComparable = registerEvidence(buildSyntheticJson("Estudo A", "-120.0", "CUMULATIVE_DISPLACEMENT", "LENGTH", "mm", "REF_GNSS_MACEIO_01", "CONFIRMED", "AWAY_FROM_SENSOR_NEGATIVE"));
        UUID rightComparable = registerEvidence(buildSyntheticJson("Estudo B", "-185.5", "CUMULATIVE_DISPLACEMENT", "LENGTH", "mm", "REF_GNSS_MACEIO_01", "CONFIRMED", "AWAY_FROM_SENSOR_NEGATIVE"));
        UUID rightUnconfirmedRef = registerEvidence(buildSyntheticJson("Estudo B sem ref", "-185.5", "CUMULATIVE_DISPLACEMENT", "LENGTH", "mm", null, "UNCONFIRMED", "AWAY_FROM_SENSOR_NEGATIVE"));
        UUID rightDifferentRef = registerEvidence(buildSyntheticJson("Estudo B outra ref", "-185.5", "CUMULATIVE_DISPLACEMENT", "LENGTH", "mm", "REF_GNSS_MACEIO_02", "CONFIRMED", "AWAY_FROM_SENSOR_NEGATIVE"));
        UUID rightOppositeSign = registerEvidence(buildSyntheticJson("Estudo B sinal oposto", "-185.5", "CUMULATIVE_DISPLACEMENT", "LENGTH", "mm", "REF_GNSS_MACEIO_01", "CONFIRMED", "AWAY_FROM_SENSOR_POSITIVE"));
        UUID rightIncompatibleAndNoRef = registerEvidence(buildSyntheticJson("Estudo B incomp sem ref", "-185.5", "ESTIMATED_RATE", "LENGTH_PER_TIME", "mm/ano", null, "UNCONFIRMED", "AWAY_FROM_SENSOR_NEGATIVE"));

        // 1) Compatível sob condições registradas
        MvcResult comparableRes = assess(leftComparable, rightComparable)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("COMPARABLE_UNDER_RECORDED_CONDITIONS"))
                .andExpect(jsonPath("$.reasons.length()").value(0))
                .andReturn();
        System.out.println("COMPARABLE_ASSESSMENT_JSON=" + comparableRes.getResponse().getContentAsString(StandardCharsets.UTF_8));

        // 2) Mesmos números, referência não confirmada -> INSUFFICIENT_DATA
        assess(leftComparable, rightUnconfirmedRef)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("INSUFFICIENT_DATA"))
                .andExpect(jsonPath("$.reasons[0].code").value("MEASUREMENT_REFERENCE_NOT_CONFIRMED"));

        // 3) Mesmos números, referência distinta -> NOT_DIRECTLY_COMPARABLE
        assess(leftComparable, rightDifferentRef)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("NOT_DIRECTLY_COMPARABLE"))
                .andExpect(jsonPath("$.reasons[0].code").value("MEASUREMENT_REFERENCE_DIFFERENT"));

        // 4) Mesmos números, sinal oposto -> NOT_DIRECTLY_COMPARABLE
        assess(leftComparable, rightOppositeSign)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("NOT_DIRECTLY_COMPARABLE"))
                .andExpect(jsonPath("$.reasons[0].code").value("SIGN_CONVENTION_OPPOSITE"));

        // 5) Incompatibilidade conhecida + referência ausente -> NOT_DIRECTLY_COMPARABLE com ambos os grupos de motivos
        assess(leftComparable, rightIncompatibleAndNoRef)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("NOT_DIRECTLY_COMPARABLE"))
                .andExpect(jsonPath("$.reasons[?(@.category=='INCOMPATIBILITY')]").exists())
                .andExpect(jsonPath("$.reasons[?(@.category=='INSUFFICIENCY')]").exists());

        // 6) Exportação PDF rejeita payload com classificação/motivos do cliente (400)
        mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "evidenceIds": ["%s", "%s"],
                                  "classification": "COMPARABLE_UNDER_RECORDED_CONDITIONS"
                                }
                                """.formatted(leftComparable, rightIncompatibleAndNoRef)))
                .andExpect(status().isBadRequest());

        // 7) Exportação PDF aceita fingerprint válido e rejeita fingerprint desatualizado após mudança no banco (409 Conflict)
        String validFingerprint = objectMapper.readTree(
                comparableRes.getResponse().getContentAsString(StandardCharsets.UTF_8)
        ).get("assessmentFingerprint").asText();

        mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "evidenceIds", List.of(leftComparable, rightComparable),
                                "expectedAssessmentFingerprint", validFingerprint
                        ))))
                .andExpect(status().isOk());

        transactionTemplate.executeWithoutResult(status -> jdbcTemplate.update(
                "UPDATE radar.published_evidences SET spatial_reference_status = 'UNCONFIRMED', measurement_reference_id = NULL WHERE id = ?",
                rightComparable
        ));

        mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "evidenceIds", List.of(leftComparable, rightComparable),
                                "expectedAssessmentFingerprint", validFingerprint
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR_STALE_COMPARISON_ASSESSMENT"));
    }

    private org.springframework.test.web.servlet.ResultActions assess(UUID leftId, UUID rightId) throws Exception {
        return mockMvc.perform(post("/api/v1/published-evidences/comparison-assessments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "leftEvidenceId", leftId,
                        "rightEvidenceId", rightId
                ))));
    }

    private UUID registerEvidence(String jsonPayload) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/published-evidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andReturn();
        UUID id = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
        createdIds.add(id);
        return id;
    }

    private String buildSyntheticJson(
            String ref,
            String valueText,
            String quantityCode,
            String unitDimCode,
            String unit,
            String referenceId,
            String spatialRefStatus,
            String signPolarity
    ) {
        String refJson = (referenceId == null) ? "null" : "\"" + referenceId + "\"";
        return """
                {
                  "bibliographicReference": "%s",
                  "sourceUrl": "https://example.org/synthetic",
                  "sourceLocation": "Section 2",
                  "spatialScopeText": "Bom Parto, Maceió/AL — EPSG:4326",
                  "reportedPointOrArea": "Ponto Alvo X",
                  "sensorPlatform": "Sentinel-1A",
                  "quantityMeasured": "%s",
                  "measurementDirection": "linha de visada (LOS)",
                  "reportedValueSummary": "%s",
                  "unit": "%s",
                  "observationPeriod": "2019-01 a 2023-06",
                  "signConvention": "Convenção explícita (%s)",
                  "spatialReference": "Referência EPSG:4326 / %s",
                  "spatialReferenceStatus": "%s",
                  "observationsAndLimitations": "Registro sintético de controle.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "%s",
                      "unit": "%s",
                      "periodText": "2019-01 a 2023-06"
                    }
                  ],
                  "measurementQuantityCode": "%s",
                  "measurementDirectionCode": "LINE_OF_SIGHT",
                  "unitDimensionCode": "%s",
                  "periodStartIso": "2019-01",
                  "periodEndIso": "2023-06",
                  "periodGranularity": "YEAR_MONTH",
                  "reportedAreaCode": "POINT_ALVO_X",
                  "reportedAreaType": "POINT",
                  "reportedAreaConfirmationStatus": "CONFIRMED",
                  "measurementReferenceId": %s,
                  "signConventionStatus": "CONFIRMED",
                  "signConventionPolarity": "%s"
                }
                """.formatted(
                ref,
                quantityCode,
                valueText,
                unit,
                signPolarity,
                referenceId != null ? referenceId : "não confirmada",
                spatialRefStatus,
                valueText,
                unit,
                quantityCode,
                unitDimCode,
                refJson,
                signPolarity
        );
    }
}
