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
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Complemento de validação em PostGIS isolado:
 * 1) Migração real V5 -> V6 preservando registros existentes e textos originais;
 * 2) Proteção contra falsa referência comum (mesmo município/bairro/CRS sem measurementReferenceId confirmado);
 * 3) Reexecução dos testes negativos de constraints da Fase 4 (V4) no PostGIS isolado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DisplayName("Complemento de Validação — V5->V6, Falsa Referência Comum e Constraints V4 em PostGIS Isolado")
class PostGisComparisonEngineValidationSupplementTest {

    private static final UUID DEFAULT_ORG_ID = UUID.fromString("d3b07384-d113-40a2-9721-a53b2169b821");
    private static final String MACEIO_AOI_WKT =
            "POLYGON ((-35.795 -9.680, -35.710 -9.680, -35.710 -9.600, -35.795 -9.600, -35.795 -9.680))";
    private static final String VALID_SHA =
            "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    @DynamicPropertySource
    static void configureIsolatedPostGis(DynamicPropertyRegistry registry) {
        String pgPort = System.getProperty("ISOLATED_PG_PORT", "15436");
        String pgDb = System.getProperty("ISOLATED_PG_DB", "radar_comparison_validation_test");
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

    private final List<UUID> createdPublishedIds = new ArrayList<>();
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
            createdPublishedIds.forEach(id -> {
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
        createdPublishedIds.clear();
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
    @DisplayName("1. Migração real V5 -> V6 preserva registro inserido no formato V5, textos originais e nulos/defaults estruturados")
    void shouldMigrateFromV5ToV6PreservingOriginalTextsAndOptionalStructuredFields() {
        String pgPort = System.getProperty("ISOLATED_PG_PORT", "15436");
        String pgV5V6Db = System.getProperty("ISOLATED_PG_V5V6_DB", "radar_v5_to_v6_test");
        String pgUser = System.getProperty("ISOLATED_PG_USER", "radar_test");
        String pgPass = System.getProperty("ISOLATED_PG_PASS", "radar_test_isolated");
        String v5Url = "jdbc:postgresql://localhost:" + pgPort + "/" + pgV5V6Db;

        DriverManagerDataSource v5DataSource = new DriverManagerDataSource(v5Url, pgUser, pgPass);
        v5DataSource.setDriverClassName("org.postgresql.Driver");
        JdbcTemplate v5Jdbc = new JdbcTemplate(v5DataSource);

        assertThat(pgV5V6Db).isNotEqualTo("radar_db");
        v5Jdbc.execute("DROP SCHEMA IF EXISTS radar CASCADE");
        v5Jdbc.execute("CREATE SCHEMA radar");

        // 1) Inicia banco isolado especificamente em V1–V5
        Flyway.configure()
                .dataSource(v5DataSource)
                .schemas("radar")
                .defaultSchema("radar")
                .locations("classpath:db/migration")
                .target("5")
                .load()
                .migrate();

        List<String> versionsBeforeV6 = v5Jdbc.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versionsBeforeV6).containsExactly("1", "2", "3", "4", "5");

        Integer v6ColCountBefore = v5Jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'radar' AND table_name = 'published_evidences' AND column_name = 'measurement_quantity_code'",
                Integer.class
        );
        assertThat(v6ColCountBefore).isZero();

        // 2) Insere registro completo somente no formato V5
        UUID v5EvidenceId = UUID.randomUUID();
        UUID v5ObsId = UUID.randomUUID();
        v5Jdbc.update(
                """
                INSERT INTO radar.published_evidences (
                    id, evidence_origin, bibliographic_reference, source_url, source_location,
                    spatial_scope_text, reported_point_or_area, sensor_platform, quantity_measured,
                    measurement_direction, reported_value_summary, unit, observation_period,
                    sign_convention, spatial_reference, spatial_reference_status, observations_and_limitations
                ) VALUES (?, 'EXTERNAL_PUBLISHED_EVIDENCE', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'UNCONFIRMED', ?)
                """,
                v5EvidenceId,
                "Lima et al. (2025) [pré-V6]",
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
                "Preservar como reportada pelo artigo; não inferir, inverter ou converter.",
                "não confirmada nesta ficha",
                "Evidência externa publicada; não é resultado gerado pelo Radar++."
        );
        v5Jdbc.update(
                """
                INSERT INTO radar.published_evidence_observations (
                    id, published_evidence_id, display_order, value_text, unit, period_text, notes
                ) VALUES (?, ?, 1, '−201,2', 'mm', '2016–2024', 'Registro inserido antes da V6.')
                """,
                v5ObsId,
                v5EvidenceId
        );

        // 3) Aplica V6 sobre os dados já persistidos na V5
        Flyway.configure()
                .dataSource(v5DataSource)
                .schemas("radar")
                .defaultSchema("radar")
                .locations("classpath:db/migration")
                .target("6")
                .load()
                .migrate();

        List<String> versionsAfterV6 = v5Jdbc.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versionsAfterV6).containsExactly("1", "2", "3", "4", "5", "6");

        Map<String, Object> row = v5Jdbc.queryForMap(
                "SELECT * FROM radar.published_evidences WHERE id = ?",
                v5EvidenceId
        );
        assertThat(row.get("bibliographic_reference")).isEqualTo("Lima et al. (2025) [pré-V6]");
        assertThat(row.get("source_url")).isEqualTo("https://www.mdpi.com/2072-4292/17/24/3974#sec4");
        assertThat(row.get("source_location")).isEqualTo("§4.1 e Figuras 9–10");
        assertThat(row.get("spatial_scope_text")).isEqualTo("Bom Parto, Maceió/AL");
        assertThat(row.get("reported_point_or_area")).isEqualTo("Bom Parto, área A1, Maceió");
        assertThat(row.get("sensor_platform")).isEqualTo("Sentinel-1A, órbita descendente");
        assertThat(row.get("quantity_measured")).isEqualTo("deslocamento acumulado");
        assertThat(row.get("measurement_direction")).isEqualTo("linha de visada (LOS)");
        assertThat(row.get("reported_value_summary")).isEqualTo("−201,2 mm acumulados");
        assertThat(row.get("unit")).isEqualTo("mm");
        assertThat(row.get("observation_period")).isEqualTo("2016–2024");
        assertThat(row.get("sign_convention")).isEqualTo("Preservar como reportada pelo artigo; não inferir, inverter ou converter.");
        assertThat(row.get("spatial_reference")).isEqualTo("não confirmada nesta ficha");
        assertThat(row.get("spatial_reference_status")).isEqualTo("UNCONFIRMED");
        assertThat(row.get("observations_and_limitations")).isEqualTo("Evidência externa publicada; não é resultado gerado pelo Radar++.");

        // Novos campos estruturados opcionais ficam NULL / UNCONFIRMED até enriquecimento explícito
        assertThat(row.get("measurement_quantity_code")).isNull();
        assertThat(row.get("measurement_direction_code")).isNull();
        assertThat(row.get("unit_dimension_code")).isNull();
        assertThat(row.get("period_start_iso")).isNull();
        assertThat(row.get("period_end_iso")).isNull();
        assertThat(row.get("period_granularity")).isNull();
        assertThat(row.get("reported_area_code")).isNull();
        assertThat(row.get("reported_area_type")).isNull();
        assertThat(row.get("reported_area_confirmation_status")).isEqualTo("UNCONFIRMED");
        assertThat(row.get("measurement_reference_id")).isNull();
        assertThat(row.get("sign_convention_status")).isEqualTo("UNCONFIRMED");
        assertThat(row.get("sign_convention_polarity")).isNull();

        Map<String, Object> obsRow = v5Jdbc.queryForMap(
                "SELECT * FROM radar.published_evidence_observations WHERE id = ?",
                v5ObsId
        );
        assertThat(obsRow.get("value_text")).isEqualTo("−201,2");
        assertThat(obsRow.get("unit")).isEqualTo("mm");
        assertThat(obsRow.get("period_text")).isEqualTo("2016–2024");

        // 4) Confirma também carregamento pelo adapter JPA sobre registro sem colunas V6
        UUID jpaLegacyRowId = UUID.randomUUID();
        UUID jpaLegacyObsId = UUID.randomUUID();
        createdPublishedIds.add(jpaLegacyRowId);
        transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.update(
                    """
                    INSERT INTO radar.published_evidences (
                        id, evidence_origin, bibliographic_reference, source_url, source_location,
                        spatial_scope_text, reported_point_or_area, sensor_platform, quantity_measured,
                        measurement_direction, reported_value_summary, unit, observation_period,
                        sign_convention, spatial_reference, spatial_reference_status, observations_and_limitations
                    ) VALUES (?, 'EXTERNAL_PUBLISHED_EVIDENCE', 'Registro estilo V5', 'https://example.org/v5', '§1',
                              'Bom Parto, Maceió/AL', 'Área A1', 'Sentinel-1A', 'deslocamento acumulado',
                              'LOS', '-10 mm', 'mm', '2020-2021', 'Convenção original', 'não confirmada', 'UNCONFIRMED', 'Limitação original')
                    """,
                    jpaLegacyRowId
            );
            jdbcTemplate.update(
                    """
                    INSERT INTO radar.published_evidence_observations (
                        id, published_evidence_id, display_order, value_text, unit, period_text, notes
                    ) VALUES (?, ?, 1, '-10', 'mm', '2020-2021', NULL)
                    """,
                    jpaLegacyObsId,
                    jpaLegacyRowId
            );
        });

        PublishedEvidence loaded = publishedEvidenceRepository.findById(jpaLegacyRowId).orElseThrow();
        assertThat(loaded.bibliographicReference()).isEqualTo("Registro estilo V5");
        assertThat(loaded.reportedValueSummary()).isEqualTo("-10 mm");
        assertThat(loaded.comparisonMetadata()).isEqualTo(PublishedEvidenceComparisonMetadata.unstructured());
    }

    @Test
    @DisplayName("2. Proteção contra falsa referência comum: mesmo município, bairro/área textual e CRS sem measurementReferenceId confirmado retorna INSUFFICIENT_DATA")
    void shouldPreventFalseCommonReferenceWhenCityNeighborhoodAreaAndCrsMatch() throws Exception {
        UUID leftId = registerViaApi(buildSameTextualPlaceAndCrsJson(
                "Estudo 1 — Bom Parto CRS comum", "-120.0", "UNCONFIRMED", null
        ));
        UUID rightUnconfirmedId = registerViaApi(buildSameTextualPlaceAndCrsJson(
                "Estudo 2 — Bom Parto CRS comum", "-145.0", "UNCONFIRMED", null
        ));
        UUID rightPartialId = registerViaApi(buildSameTextualPlaceAndCrsJson(
                "Estudo 3 — Bom Parto CRS parcial", "-145.0", "PARTIALLY_DESCRIBED", null
        ));
        UUID leftConfirmedWithoutRefId = registerViaApi(buildSameTextualPlaceAndCrsJson(
                "Estudo 4 — Status CONFIRMED sem ID", "-120.0", "CONFIRMED", null
        ));

        for (List<UUID> pair : List.of(
                List.of(leftId, rightUnconfirmedId),
                List.of(leftId, rightPartialId),
                List.of(leftConfirmedWithoutRefId, rightUnconfirmedId)
        )) {
            mockMvc.perform(post("/api/v1/published-evidences/comparison-assessments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "leftEvidenceId", pair.get(0),
                                    "rightEvidenceId", pair.get(1)
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.classification").value("INSUFFICIENT_DATA"))
                    .andExpect(jsonPath("$.evaluatedCriteria.measurementReference").value("NOT_CONFIRMED"))
                    .andExpect(jsonPath("$.reasons.length()").value(1))
                    .andExpect(jsonPath("$.reasons[0].code").value("MEASUREMENT_REFERENCE_NOT_CONFIRMED"));
        }
    }

    @Test
    @DisplayName("3. Reexecução em PostGIS isolado dos testes negativos de constraints da Fase 4 (V4)")
    void shouldEnforcePendingPhase4NegativeConstraintsInIsolatedPostGis() {
        Instant t1 = Instant.parse("2023-01-04T08:02:49Z");
        Instant t2 = Instant.parse("2023-01-16T08:02:48Z");
        Instant now = Instant.now();
        PolygonGeometry aoiGeom = PolygonGeometry.fromWkt(MACEIO_AOI_WKT);

        AreaOfInterest aoi = aoiRepository.save(AreaOfInterest.create(
                AoiId.random(),
                OrganizationId.of(DEFAULT_ORG_ID),
                "AOI Constraints V4 " + UUID.randomUUID().toString().substring(0, 8),
                aoiGeom,
                250.0
        ));
        createdAois.add(aoi.getId().value());

        SarSceneEvidence refScene = scientificEvidenceRepository.saveScene(new SarSceneEvidence(
                UUID.randomUUID(), "ASF", "S1A-V4NEG-REF-" + UUID.randomUUID(),
                "Sentinel-1A", "SLC", "IW", "VV", t1, t1.plusSeconds(30), 9, OrbitDirection.DESCENDING,
                aoiGeom, Map.of("source", "isolated-v4-neg"), "ASF DAAC", now, now
        ));
        createdScenes.add(refScene.id());

        SarSceneEvidence secScene = scientificEvidenceRepository.saveScene(new SarSceneEvidence(
                UUID.randomUUID(), "ASF", "S1A-V4NEG-SEC-" + UUID.randomUUID(),
                "Sentinel-1A", "SLC", "IW", "VV", t2, t2.plusSeconds(30), 9, OrbitDirection.DESCENDING,
                aoiGeom, Map.of("source", "isolated-v4-neg"), "ASF DAAC", now, now
        ));
        createdScenes.add(secScene.id());

        ProcessingRun run = scientificEvidenceRepository.saveProcessingRun(new ProcessingRun(
                UUID.randomUUID(), AoiId.of(aoi.getId().value()), null, refScene.id(), secScene.id(),
                null, null, ProcessingRunModality.BURST_INSAR, "hyp3-isce2", "v1.0",
                Map.of("looks", "5x1"), ProcessingRunStatus.COMPLETED, "idem-neg-" + UUID.randomUUID(),
                "corr-neg", null, now, now, now, now
        ));
        createdRuns.add(run.id());

        InSarProduct product = scientificEvidenceRepository.saveProduct(new InSarProduct(
                UUID.randomUUID(), run.id(), InSarProductType.LOS_DISPLACEMENT, t1, t2,
                MeasurementComponent.LOS, "EPSG:32725", "mm", aoiGeom, "v1.0", Map.of(), now
        ));
        createdProducts.add(product.id());

        ProductArtifact validArtifact = scientificEvidenceRepository.saveArtifact(new ProductArtifact(
                UUID.randomUUID(), product.id(), "los_disp.tif", ArtifactType.LOS_DISPLACEMENT_GEOTIFF,
                "/tmp/los_disp.tif", 1024L, new Sha256Checksum(VALID_SHA), "EPSG:32725", -9999.0, BigDecimal.valueOf(20.0), now
        ));
        createdArtifacts.add(validArtifact.id());

        ProductQualityAssessment qa = scientificEvidenceRepository.saveQualityAssessment(new ProductQualityAssessment(
                UUID.randomUUID(), product.id(), new BigDecimal("0.2000"), new BigDecimal("0.9000"), new BigDecimal("0.5500"),
                900L, 1000L, new BigDecimal("95.00"), true, QualityVerdict.ACCEPTED,
                List.of(), List.of("Medição exclusivamente LOS"), "qa-v1", now
        ));
        createdQa.add(qa.id());

        LosObservation obs = scientificEvidenceRepository.saveLosObservation(new LosObservation(
                UUID.randomUUID(), product.id(), qa.id(), ObservationGeometry.fromWkt("POINT (-35.75 -9.64)"),
                new BigDecimal("-14.5000"), LosUnit.MILLIMETERS, t1, t2, MeasurementComponent.LOS,
                Map.of("orbit", "DESCENDING"), new BigDecimal("1.5000"), LosUnit.MILLIMETERS, now
        ));
        createdObservations.add(obs.id());

        TechnicalInterpretation interp = scientificEvidenceRepository.saveTechnicalInterpretation(new TechnicalInterpretation(
                UUID.randomUUID(), obs.id(), product.id(), qa.id(),
                "Interpretação técnica isolada para validar ON DELETE RESTRICT.",
                "Sem conversão vertical ou classificação automática.",
                "Auditor Técnico", "Especialista InSAR", 1, ReviewStatus.DRAFT, now, now
        ));
        createdInterpretations.add(interp.id());

        // 3.1 SHA-256 inválido rejeitado pela constraint CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_artifacts
                (id, insar_product_id, artifact_name, artifact_type, storage_uri, size_bytes, checksum_sha256)
                VALUES (?, ?, 'bad_sha.tif', 'COHERENCE_GEOTIFF', '/tmp/bad_sha.tif', 100, 'sha256-invalido')
                """,
                UUID.randomUUID(), product.id()
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 3.2 Coerência fora de faixa (> 1.0) e min > mean rejeitadas por CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_quality_assessments
                (id, insar_product_id, coherence_min, coherence_max, coherence_mean, valid_pixels, total_pixels, aoi_coverage_pct, phase_integrity_valid, qa_verdict, rule_version)
                VALUES (?, ?, 0.10, 1.25, 0.50, 100, 200, 95.00, true, 'ACCEPTED', 'qa-v1')
                """,
                UUID.randomUUID(), product.id()
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_quality_assessments
                (id, insar_product_id, coherence_min, coherence_max, coherence_mean, valid_pixels, total_pixels, aoi_coverage_pct, phase_integrity_valid, qa_verdict, rule_version)
                VALUES (?, ?, 0.70, 0.90, 0.50, 100, 200, 95.00, true, 'ACCEPTED', 'qa-v1')
                """,
                UUID.randomUUID(), product.id()
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 3.3 valid_pixels > total_pixels rejeitado por CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_quality_assessments
                (id, insar_product_id, coherence_min, coherence_max, coherence_mean, valid_pixels, total_pixels, aoi_coverage_pct, phase_integrity_valid, qa_verdict, rule_version)
                VALUES (?, ?, 0.20, 0.90, 0.50, 201, 200, 95.00, true, 'ACCEPTED', 'qa-v1')
                """,
                UUID.randomUUID(), product.id()
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 3.4 Componente incompatível (!= 'LOS') em los_observations rejeitado por CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.los_observations
                (id, insar_product_id, quality_assessment_id, location_wgs84, los_value, unit, observation_start, observation_end, measurement_component, uncertainty_value, uncertainty_unit)
                VALUES (?, ?, ?, ST_SetSRID(ST_MakePoint(-35.75, -9.64), 4326), -5.0, 'mm', ?, ?, 'NON_LOS', 1.0, 'mm')
                """,
                UUID.randomUUID(), product.id(), qa.id(), Timestamp.from(t1), Timestamp.from(t2)
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 3.5 ON DELETE RESTRICT impede exclusão de cena SAR, QA e observação LOS referenciadas
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.sar_scenes WHERE id = ?", refScene.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.product_quality_assessments WHERE id = ?", qa.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.los_observations WHERE id = ?", obs.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID registerViaApi(String payload) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/published-evidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        UUID id = UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
        createdPublishedIds.add(id);
        return id;
    }

    private String buildSameTextualPlaceAndCrsJson(
            String ref,
            String valueText,
            String spatialRefStatus,
            String measurementReferenceId
    ) {
        String refIdJson = (measurementReferenceId == null) ? "null" : "\"" + measurementReferenceId + "\"";
        return """
                {
                  "bibliographicReference": "%s",
                  "sourceUrl": "https://example.org/bom-parto-same-crs",
                  "sourceLocation": "Seção 3",
                  "spatialScopeText": "Maceió/AL — Bom Parto",
                  "reportedPointOrArea": "Bom Parto, área central (EPSG:4326)",
                  "sensorPlatform": "Sentinel-1A, órbita descendente",
                  "quantityMeasured": "deslocamento acumulado",
                  "measurementDirection": "linha de visada (LOS)",
                  "reportedValueSummary": "%s",
                  "unit": "mm",
                  "observationPeriod": "2018-01 a 2023-06",
                  "signConvention": "Afastamento do sensor negativo (AWAY_FROM_SENSOR_NEGATIVE)",
                  "spatialReference": "SIRGAS 2000 / EPSG:4326 — Município Maceió, bairro Bom Parto",
                  "spatialReferenceStatus": "%s",
                  "observationsAndLimitations": "Mesmo município, bairro textual e CRS, porém sem referência de medição comum confirmada.",
                  "observations": [
                    {
                      "displayOrder": 1,
                      "valueText": "%s",
                      "unit": "mm",
                      "periodText": "2018-01 a 2023-06"
                    }
                  ],
                  "measurementQuantityCode": "CUMULATIVE_DISPLACEMENT",
                  "measurementDirectionCode": "LINE_OF_SIGHT",
                  "unitDimensionCode": "LENGTH",
                  "periodStartIso": "2018-01",
                  "periodEndIso": "2023-06",
                  "periodGranularity": "YEAR_MONTH",
                  "reportedAreaCode": "BOM_PARTO_AREA_CENTRAL",
                  "reportedAreaType": "AREA",
                  "reportedAreaConfirmationStatus": "CONFIRMED",
                  "measurementReferenceId": %s,
                  "signConventionStatus": "CONFIRMED",
                  "signConventionPolarity": "AWAY_FROM_SENSOR_NEGATIVE"
                }
                """.formatted(ref, valueText, spatialRefStatus, valueText, refIdJson);
    }
}
