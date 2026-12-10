package com.ass.br.apiradar.evidence.infrastructure;

import com.ass.br.apiradar.evidence.domain.model.*;
import com.ass.br.apiradar.evidence.domain.ports.output.PublishedEvidenceRepositoryPort;
import com.ass.br.apiradar.evidence.domain.ports.output.ScientificEvidenceRepositoryPort;
import com.ass.br.apiradar.shared.domain.model.AoiId;
import com.ass.br.apiradar.shared.domain.model.OrganizationId;
import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;
import com.ass.br.apiradar.territory.domain.model.AreaOfInterest;
import com.ass.br.apiradar.territory.domain.ports.output.AreaOfInterestRepositoryPort;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste real contra PostGIS isolado (padrão localhost:15436/radar_bom_parto_test)
 * validando Flyway V1–V5, cadeia científica da Fase 4 e fluxo completo REST + PDF de evidências publicadas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DisplayName("Fase 4 + V5 — Integração PostGIS Isolado de Evidências Publicadas e Ficha Bom Parto")
class PostGisPublishedEvidenceIntegrationTest {

    private static final UUID DEFAULT_ORG_ID = UUID.fromString("d3b07384-d113-40a2-9721-a53b2169b821");
    private static final String MACEIO_AOI_WKT =
            "POLYGON ((-35.795 -9.680, -35.710 -9.680, -35.710 -9.600, -35.795 -9.600, -35.795 -9.680))";
    private static final String SHA_TEST =
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    @DynamicPropertySource
    static void configureIsolatedPostGis(DynamicPropertyRegistry registry) {
        String pgPort = System.getProperty("ISOLATED_PG_PORT", "15436");
        String pgDb = System.getProperty("ISOLATED_PG_DB", "radar_bom_parto_test");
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

    @Autowired
    private PublishedEvidenceRepositoryPort publishedEvidenceRepository;

    @Autowired
    private ScientificEvidenceRepositoryPort scientificEvidenceRepository;

    @Autowired
    private AreaOfInterestRepositoryPort aoiRepository;

    private final List<UUID> createdPublishedEvidences = new ArrayList<>();
    private final List<UUID> createdInterpretations = new ArrayList<>();
    private final List<UUID> createdObservations = new ArrayList<>();
    private final List<UUID> createdQa = new ArrayList<>();
    private final List<UUID> createdArtifacts = new ArrayList<>();
    private final List<UUID> createdProducts = new ArrayList<>();
    private final List<UUID> createdRuns = new ArrayList<>();
    private final List<UUID> createdScenes = new ArrayList<>();
    private final List<UUID> createdAois = new ArrayList<>();

    @AfterEach
    void cleanup() {
        transactionTemplate.executeWithoutResult(status -> {
            createdPublishedEvidences.forEach(id -> {
                jdbcTemplate.update("DELETE FROM radar.published_evidence_observations WHERE published_evidence_id = ?", id);
                jdbcTemplate.update("DELETE FROM radar.published_evidences WHERE id = ?", id);
            });
            createdInterpretations.forEach(id -> jdbcTemplate.update("DELETE FROM radar.technical_interpretations WHERE id = ?", id));
            createdObservations.forEach(id -> jdbcTemplate.update("DELETE FROM radar.los_observations WHERE id = ?", id));
            createdQa.forEach(id -> jdbcTemplate.update("DELETE FROM radar.product_quality_assessments WHERE id = ?", id));
            createdArtifacts.forEach(id -> jdbcTemplate.update("DELETE FROM radar.product_artifacts WHERE id = ?", id));
            createdProducts.forEach(id -> jdbcTemplate.update("DELETE FROM radar.insar_products WHERE id = ?", id));
            createdRuns.forEach(id -> jdbcTemplate.update("DELETE FROM radar.processing_runs WHERE id = ?", id));
            createdScenes.forEach(id -> jdbcTemplate.update("DELETE FROM radar.sar_scenes WHERE id = ?", id));
            createdAois.forEach(id -> jdbcTemplate.update("DELETE FROM radar.areas_of_interest WHERE id = ?", id));
        });
        createdPublishedEvidences.clear();
        createdInterpretations.clear();
        createdObservations.clear();
        createdQa.clear();
        createdArtifacts.clear();
        createdProducts.clear();
        createdRuns.clear();
        createdScenes.clear();
        createdAois.clear();
    }

    @Test
    @DisplayName("1. Confirma Flyway V1–V5 aplicados no PostGIS isolado e independência estrutural entre V4 e V5")
    void shouldVerifyFlywayV1ToV5AndPhase4ChainInIsolatedPostGis() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5");

        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'radar'",
                String.class
        );
        assertThat(tables).contains(
                "sar_scenes", "sar_bursts", "processing_runs", "insar_products",
                "product_artifacts", "product_quality_assessments", "los_observations",
                "technical_interpretations", "published_evidences", "published_evidence_observations"
        );

        // Valida round-trip da cadeia da Fase 4 no banco isolado (sem tocar no banco de trabalho)
        Instant t1 = Instant.parse("2023-01-04T08:02:49Z");
        Instant t2 = Instant.parse("2023-01-16T08:02:48Z");
        PolygonGeometry aoiGeom = PolygonGeometry.fromWkt(MACEIO_AOI_WKT);
        AreaOfInterest aoi = aoiRepository.save(AreaOfInterest.create(
                AoiId.random(),
                OrganizationId.of(DEFAULT_ORG_ID),
                "AOI Isolada Fase 4 " + UUID.randomUUID().toString().substring(0, 8),
                aoiGeom,
                250.0
        ));
        createdAois.add(aoi.getId().value());

        SarSceneEvidence refScene = scientificEvidenceRepository.saveScene(new SarSceneEvidence(
                UUID.randomUUID(), "ASF", "S1A-ISO-REF-" + UUID.randomUUID(),
                "Sentinel-1A", "SLC", "IW", "VV", t1, t1.plusSeconds(30), 24, OrbitDirection.DESCENDING,
                aoiGeom, Map.of("source", "isolated-test"), "ASF DAAC", Instant.now(), Instant.now()
        ));
        createdScenes.add(refScene.id());

        SarSceneEvidence secScene = scientificEvidenceRepository.saveScene(new SarSceneEvidence(
                UUID.randomUUID(), "ASF", "S1A-ISO-SEC-" + UUID.randomUUID(),
                "Sentinel-1A", "SLC", "IW", "VV", t2, t2.plusSeconds(30), 24, OrbitDirection.DESCENDING,
                aoiGeom, Map.of("source", "isolated-test"), "ASF DAAC", Instant.now(), Instant.now()
        ));
        createdScenes.add(secScene.id());

        ProcessingRun run = scientificEvidenceRepository.saveProcessingRun(new ProcessingRun(
                UUID.randomUUID(), AoiId.of(aoi.getId().value()), null, refScene.id(), secScene.id(),
                null, null, ProcessingRunModality.BURST_INSAR, "hyp3-isce2", "v1.0",
                Map.of("looks", "5x1"), ProcessingRunStatus.COMPLETED, "idem-" + UUID.randomUUID(),
                "corr-iso", null, Instant.now(), Instant.now(), Instant.now(), Instant.now()
        ));
        createdRuns.add(run.id());

        InSarProduct product = scientificEvidenceRepository.saveProduct(new InSarProduct(
                UUID.randomUUID(), run.id(), InSarProductType.LOS_DISPLACEMENT, t1, t2,
                MeasurementComponent.LOS, "EPSG:4326", "mm", aoiGeom, "v1", Map.of(), Instant.now()
        ));
        createdProducts.add(product.id());

        ProductArtifact artifact = scientificEvidenceRepository.saveArtifact(new ProductArtifact(
                UUID.randomUUID(), product.id(), "los.tif", ArtifactType.LOS_DISPLACEMENT_GEOTIFF,
                "/tmp/los.tif", 1024L, new Sha256Checksum(SHA_TEST), "EPSG:4326", -9999.0, BigDecimal.valueOf(20.0), Instant.now()
        ));
        createdArtifacts.add(artifact.id());

        ProductQualityAssessment qa = scientificEvidenceRepository.saveQualityAssessment(new ProductQualityAssessment(
                UUID.randomUUID(), product.id(), new BigDecimal("0.15"), new BigDecimal("0.85"), new BigDecimal("0.45"),
                800L, 1000L, new BigDecimal("80.00"), true, QualityVerdict.ACCEPTABLE_WITH_RESERVATIONS,
                List.of("coerência moderada"), List.of("apenas LOS"), "qa-v1", Instant.now()
        ));
        createdQa.add(qa.id());

        LosObservation los = scientificEvidenceRepository.saveLosObservation(new LosObservation(
                UUID.randomUUID(), product.id(), qa.id(), ObservationGeometry.fromWkt("POINT (-35.75 -9.64)"),
                new BigDecimal("-12.50"), LosUnit.MILLIMETERS, t1, t2, MeasurementComponent.LOS,
                Map.of("orbit", "DESCENDING"), new BigDecimal("2.10"), LosUnit.MILLIMETERS, Instant.now()
        ));
        createdObservations.add(los.id());

        TechnicalInterpretation interp = scientificEvidenceRepository.saveTechnicalInterpretation(new TechnicalInterpretation(
                UUID.randomUUID(), los.id(), product.id(), qa.id(),
                "Observação estritamente LOS isolada.", "Sem conversão ou risco automático.",
                "Auditor Técnico", "Especialista InSAR", 1, ReviewStatus.REVIEWED, Instant.now(), Instant.now()
        ));
        createdInterpretations.add(interp.id());

        Optional<ScientificEvidenceChain> chain = scientificEvidenceRepository.findEvidenceChainByProcessingRunId(run.id());
        assertThat(chain).isPresent();
        assertThat(chain.get().losObservationsByProductId().get(product.id())).hasSize(1);
        assertThat(chain.get().interpretationsByObservationId().get(los.id())).hasSize(1);
    }

    @Test
    @DisplayName("2. Cadastra Lima (2025) e Vassileva (2021) via API REST, persiste no PostGIS isolado e exporta PDF lado a lado")
    void shouldRegisterQueryCompareAndExportPdfViaRestEndpoints() throws Exception {
        String limaPayload = """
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
                      "notes": "Ponto de Bom Parto, área A1, Sentinel-1A órbita descendente."
                    }
                  ]
                }
                """;

        String vassilevaPayload = """
                {
                  "bibliographicReference": "Vassileva et al. (2021)",
                  "sourceUrl": "https://gfzpublic.gfz.de/pubman/item/item_5006280_6/component/file_5006451/5006280.pdf#page=4",
                  "sourceLocation": "resultados e Figuras 2 e 6",
                  "spatialScopeText": "Bom Parto e Levada, Maceió/AL",
                  "reportedPointOrArea": "área do ponto 2; afeta partes de Bom Parto e Levada",
                  "sensorPlatform": null,
                  "quantityMeasured": "taxa vertical estimada por projeção da linha de visada",
                  "measurementDirection": "vertical estimada",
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
                      "notes": "Taxa vertical estimada por projeção da linha de visada; não usar 27 cm/ano (outra área)."
                    },
                    {
                      "displayOrder": 2,
                      "valueText": "aproximadamente 1 (por vezes próxima de zero)",
                      "unit": "cm/ano",
                      "periodText": "após o início de 2020 até novembro de 2020",
                      "notes": "Desaceleração reportada no segundo bloco sem invenção de precisão adicional."
                    }
                  ]
                }
                """;

        MvcResult limaResult = mockMvc.perform(post("/api/v1/published-evidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(limaPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.evidenceOrigin").value("EXTERNAL_PUBLISHED_EVIDENCE"))
                .andReturn();

        MvcResult vassilevaResult = mockMvc.perform(post("/api/v1/published-evidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vassilevaPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.observations.length()").value(2))
                .andReturn();

        UUID limaId = UUID.fromString(objectMapper.readTree(limaResult.getResponse().getContentAsString()).get("id").asText());
        UUID vassilevaId = UUID.fromString(objectMapper.readTree(vassilevaResult.getResponse().getContentAsString()).get("id").asText());
        createdPublishedEvidences.add(limaId);
        createdPublishedEvidences.add(vassilevaId);

        mockMvc.perform(get("/api/v1/published-evidences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + limaId + "')]").exists())
                .andExpect(jsonPath("$[?(@.id=='" + vassilevaId + "')]").exists());

        String sheetReq = objectMapper.writeValueAsString(Map.of("evidenceIds", List.of(limaId, vassilevaId)));

        mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sheetReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originGroup").value("EXTERNAL_PUBLISHED_EVIDENCE"))
                .andExpect(jsonPath("$.assessment.classification").value("INSUFFICIENT_DATA"))
                .andExpect(jsonPath("$.assessment.assessmentFingerprint").isNotEmpty())
                .andExpect(jsonPath("$.evidences.length()").value(2));

        MvcResult pdfResult = mockMvc.perform(post("/api/v1/published-evidences/comparison-sheet/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sheetReq))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".pdf")))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        String pdfText = new String(pdfBytes, StandardCharsets.US_ASCII);
        assertThat(pdfBytes.length).isGreaterThan(1500);
        assertThat(pdfText).startsWith("%PDF-1.4\n");
        assertThat(pdfText).contains("Lima et al. \\(2025\\)");
        assertThat(pdfText).contains("Vassileva et al. \\(2021\\)");
        assertThat(publishedEvidenceRepository.findById(vassilevaId)).isPresent();
    }
}
