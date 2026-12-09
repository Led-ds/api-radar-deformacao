package com.ass.br.apiradar.evidence.infrastructure;

import com.ass.br.apiradar.evidence.domain.model.*;
import com.ass.br.apiradar.evidence.domain.ports.output.ScientificEvidenceRepositoryPort;
import com.ass.br.apiradar.interferometry.domain.model.job.JobStatus;
import com.ass.br.apiradar.interferometry.domain.model.job.TrackedInSarJob;
import com.ass.br.apiradar.interferometry.domain.ports.output.InSarJobTrackingPort;
import com.ass.br.apiradar.shared.domain.model.AoiId;
import com.ass.br.apiradar.shared.domain.model.OrganizationId;
import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;
import com.ass.br.apiradar.territory.domain.model.AreaOfInterest;
import com.ass.br.apiradar.territory.domain.ports.output.AreaOfInterestRepositoryPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes reais de integração contra PostgreSQL 16 + PostGIS 3.4 validando Flyway V1–V4,
 * persistência completa da cadeia científica de evidências e todas as constraints do schema.
 */
@SpringBootTest
@ActiveProfiles("dev")
@DisplayName("Fase 4 — Integração PostGIS do Modelo de Evidências Científicas (V4)")
class PostGisScientificEvidenceIntegrationTest {

    private static final UUID DEFAULT_ORG_ID = UUID.fromString("d3b07384-d113-40a2-9721-a53b2169b821");
    private static final String MACEIO_AOI_WKT =
            "POLYGON ((-35.795 -9.680, -35.710 -9.680, -35.710 -9.600, -35.795 -9.600, -35.795 -9.680))";
    private static final String BURST_WKT =
            "POLYGON ((-35.173587 -9.754047, -35.572546 -9.66247, -35.942022 -9.577039, -35.987944 -9.780139, -35.617222 -9.861317, -35.21699 -9.948644, -35.173587 -9.754047))";
    private static final String SHA_CORR =
            "1111111111111111111111111111111111111111111111111111111111111111";

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        String pgPort = System.getProperty("POSTGRES_PORT", System.getenv().getOrDefault("POSTGRES_PORT", "5435"));
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:" + pgPort + "/radar_db");
        registry.add("spring.datasource.username", () -> "radar_user");
        registry.add("spring.datasource.password", () -> "radar_pass");
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.schemas", () -> "radar");
        registry.add("spring.flyway.default-schema", () -> "radar");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "radar");
        registry.add("radar.security.allow-demo-tenant", () -> "true");
    }

    @Autowired
    private ScientificEvidenceRepositoryPort evidenceRepository;

    @Autowired
    private AreaOfInterestRepositoryPort aoiRepository;

    @Autowired
    private InSarJobTrackingPort jobTrackingPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private final List<UUID> createdInterpretations = new ArrayList<>();
    private final List<UUID> createdObservations = new ArrayList<>();
    private final List<UUID> createdQa = new ArrayList<>();
    private final List<UUID> createdArtifacts = new ArrayList<>();
    private final List<UUID> createdProducts = new ArrayList<>();
    private final List<UUID> createdRuns = new ArrayList<>();
    private final List<String> createdJobIds = new ArrayList<>();
    private final List<UUID> createdBursts = new ArrayList<>();
    private final List<UUID> createdScenes = new ArrayList<>();
    private final List<UUID> createdAois = new ArrayList<>();

    @AfterEach
    void cleanupCreatedRecords() {
        transactionTemplate.executeWithoutResult(status -> {
            createdInterpretations.forEach(id -> jdbcTemplate.update("DELETE FROM radar.technical_interpretations WHERE id = ?", id));
            createdObservations.forEach(id -> jdbcTemplate.update("DELETE FROM radar.los_observations WHERE id = ?", id));
            createdQa.forEach(id -> jdbcTemplate.update("DELETE FROM radar.product_quality_assessments WHERE id = ?", id));
            createdArtifacts.forEach(id -> jdbcTemplate.update("DELETE FROM radar.product_artifacts WHERE id = ?", id));
            createdProducts.forEach(id -> jdbcTemplate.update("DELETE FROM radar.insar_products WHERE id = ?", id));
            createdRuns.forEach(id -> jdbcTemplate.update("DELETE FROM radar.processing_runs WHERE id = ?", id));
            createdJobIds.forEach(id -> jdbcTemplate.update("DELETE FROM radar.insar_jobs WHERE job_id = ?", id));
            createdBursts.forEach(id -> jdbcTemplate.update("DELETE FROM radar.sar_bursts WHERE id = ?", id));
            createdScenes.forEach(id -> jdbcTemplate.update("DELETE FROM radar.sar_scenes WHERE id = ?", id));
            createdAois.forEach(id -> jdbcTemplate.update("DELETE FROM radar.areas_of_interest WHERE id = ?", id));
        });

        createdInterpretations.clear();
        createdObservations.clear();
        createdQa.clear();
        createdArtifacts.clear();
        createdProducts.clear();
        createdRuns.clear();
        createdJobIds.clear();
        createdBursts.clear();
        createdScenes.clear();
        createdAois.clear();
    }

    @Test
    @DisplayName("1. Confirma Flyway V1–V4 aplicados, 8 tabelas novas e índices espaciais/únicos críticos")
    void shouldVerifyFlywayV4TablesAndCriticalIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM radar.flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4");

        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'radar'",
                String.class
        );
        assertThat(tables).contains(
                "sar_scenes",
                "sar_bursts",
                "processing_runs",
                "insar_products",
                "product_artifacts",
                "product_quality_assessments",
                "los_observations",
                "technical_interpretations"
        );

        List<String> indexes = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = 'radar'",
                String.class
        );
        assertThat(indexes).contains(
                "idx_sar_scenes_footprint_gist",
                "idx_sar_bursts_footprint_gist",
                "uq_processing_runs_idempotency",
                "uq_processing_runs_insar_job_id",
                "idx_insar_products_coverage_gist",
                "idx_product_artifacts_checksum",
                "idx_los_obs_location_gist"
        );
    }

    @Test
    @DisplayName("2. Persiste e recupera toda a cadeia rastreável Maceió e comprova independência de interpretação técnica")
    void shouldPersistAndRetrieveFullScientificEvidenceChain() {
        ChainFixture fixture = persistFullChain("maceio-chain");

        Optional<ScientificEvidenceChain> loaded = evidenceRepository.findEvidenceChainByProcessingRunId(fixture.run.id());
        assertThat(loaded).isPresent();

        ScientificEvidenceChain chain = loaded.get();
        assertThat(chain.aoiId()).isEqualTo(fixture.aoi.getId());
        assertThat(chain.referenceScene().externalSceneId()).isEqualTo(fixture.refScene.externalSceneId());
        assertThat(chain.secondaryScene().externalSceneId()).isEqualTo(fixture.secScene.externalSceneId());
        assertThat(chain.referenceBurst().relativeBurstId()).isEqualTo(18319);
        assertThat(chain.secondaryBurst().relativeBurstId()).isEqualTo(18319);
        assertThat(chain.processingRun().pipelineVersion()).isEqualTo("hyp3-isce2:v1.0");
        assertThat(chain.products()).hasSize(1);
        assertThat(chain.artifactsByProductId().get(fixture.product.id())).hasSize(1);
        assertThat(chain.artifactsByProductId().get(fixture.product.id()).get(0).checksum().value()).isEqualTo(SHA_CORR);
        assertThat(chain.qualityAssessmentsByProductId().get(fixture.product.id())).hasSize(1);
        assertThat(chain.losObservationsByProductId().get(fixture.product.id())).hasSize(1);
        assertThat(chain.interpretationsByObservationId().get(fixture.observation.id())).hasSize(1);

        // Adiciona v2 da interpretação e confirma que medição LOS e QA originais permanecem intactos
        Instant later = Instant.parse("2023-01-20T12:00:00Z");
        TechnicalInterpretation v2 = fixture.interpretation.nextVersion(
                UUID.randomUUID(),
                "Segunda revisão técnica mantendo restrição estritamente LOS.",
                "Sem conversão vertical; coerência média urbana de 0.4400.",
                "Revisor Técnico",
                "Engenheiro Geotécnico",
                later
        ).withReviewStatus(ReviewStatus.REVIEWED, later);
        createdInterpretations.add(v2.id());
        evidenceRepository.saveTechnicalInterpretation(v2);

        List<TechnicalInterpretation> versions = evidenceRepository.findInterpretationsByObservationId(fixture.observation.id());
        assertThat(versions).hasSize(2);
        assertThat(versions.get(0).interpretationVersion()).isEqualTo(1);
        assertThat(versions.get(1).interpretationVersion()).isEqualTo(2);
        assertThat(versions.get(1).reviewStatus()).isEqualTo(ReviewStatus.REVIEWED);

        LosObservation reloadedObs = evidenceRepository.findLosObservationById(fixture.observation.id()).orElseThrow();
        ProductQualityAssessment reloadedQa = evidenceRepository.findQualityAssessmentById(fixture.qa.id()).orElseThrow();
        assertThat(reloadedObs.losValue()).isEqualByComparingTo("-14.2500");
        assertThat(reloadedQa.coherenceMean()).isEqualByComparingTo("0.4400");
    }

    @Test
    @DisplayName("3. Garante constraints do PostgreSQL, FK composta QA->Produto e ON DELETE RESTRICT")
    void shouldEnforceDatabaseConstraintsAndReferentialIntegrity() {
        ChainFixture fixture = persistFullChain("constraints");

        // SHA-256 inválido rejeitado pela constraint CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_artifacts
                (id, insar_product_id, artifact_name, artifact_type, storage_uri, size_bytes, checksum_sha256)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), fixture.product.id(), "bad_sha.tif", "COHERENCE_GEOTIFF",
                "/tmp/bad_sha.tif", 100L, "invalid-sha256"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Coerência fora de faixa / min > mean rejeitada pela constraint CHECK
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_quality_assessments
                (id, insar_product_id, coherence_min, coherence_max, coherence_mean, valid_pixels, total_pixels, aoi_coverage_pct, phase_integrity_valid, qa_verdict, rule_version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), fixture.product.id(), new BigDecimal("0.70"), new BigDecimal("0.80"),
                new BigDecimal("0.50"), 100L, 200L, new BigDecimal("99.00"), true, "ACCEPTED", "qa-v1"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // valid_pixels > total_pixels rejeitado
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.product_quality_assessments
                (id, insar_product_id, coherence_min, coherence_max, coherence_mean, valid_pixels, total_pixels, aoi_coverage_pct, phase_integrity_valid, qa_verdict, rule_version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), fixture.product.id(), new BigDecimal("0.20"), new BigDecimal("0.80"),
                new BigDecimal("0.50"), 201L, 200L, new BigDecimal("99.00"), true, "ACCEPTED", "qa-v1"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Componente diferente de LOS rejeitado em los_observations
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO radar.los_observations
                (id, insar_product_id, quality_assessment_id, location_wgs84, los_value, unit, observation_start, observation_end, measurement_component, uncertainty_value, uncertainty_unit)
                VALUES (?, ?, ?, ST_SetSRID(ST_MakePoint(-35.75, -9.64), 4326), ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), fixture.product.id(), fixture.qa.id(), new BigDecimal("-5.0"), "mm",
                java.sql.Timestamp.from(Instant.parse("2023-01-04T08:02:49Z")),
                java.sql.Timestamp.from(Instant.parse("2023-01-16T08:02:48Z")),
                "NON_LOS", new BigDecimal("1.0"), "mm"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Duplicidade de (provider, external_scene_id) rejeitada
        assertThatThrownBy(() -> evidenceRepository.saveScene(new SarSceneEvidence(
                UUID.randomUUID(), fixture.refScene.provider(), fixture.refScene.externalSceneId(),
                "SENTINEL-1A", "SLC", "IW", "VV+VH",
                fixture.refScene.acquisitionStart(), fixture.refScene.acquisitionEnd(),
                9, OrbitDirection.DESCENDING, fixture.refScene.footprint(),
                Map.of(), "ASF DAAC", Instant.now(), Instant.now()
        ))).isInstanceOf(DataIntegrityViolationException.class);

        // FK composta (quality_assessment_id, insar_product_id) rejeita vínculo cruzado com outro produto
        InSarProduct otherProduct = new InSarProduct(
                UUID.randomUUID(), fixture.run.id(), InSarProductType.COHERENCE,
                Instant.parse("2023-01-04T08:02:49Z"), Instant.parse("2023-01-16T08:02:48Z"),
                MeasurementComponent.COHERENCE_INDEX, "EPSG:32725", "dimensionless",
                PolygonGeometry.fromWkt(MACEIO_AOI_WKT), "v1.0", Map.of(), Instant.now()
        );
        createdProducts.add(otherProduct.id());
        evidenceRepository.saveProduct(otherProduct);

        assertThatThrownBy(() -> evidenceRepository.saveLosObservation(new LosObservation(
                UUID.randomUUID(), otherProduct.id(), fixture.qa.id(),
                ObservationGeometry.fromWkt("POINT (-35.75 -9.64)"),
                new BigDecimal("-3.5"), LosUnit.MILLIMETERS,
                Instant.parse("2023-01-04T08:02:49Z"), Instant.parse("2023-01-16T08:02:48Z"),
                MeasurementComponent.LOS, Map.of(), new BigDecimal("1.5"), LosUnit.MILLIMETERS, Instant.now()
        ))).isInstanceOf(DataIntegrityViolationException.class);

        // ON DELETE RESTRICT impede exclusão de recursos referenciados
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.sar_scenes WHERE id = ?", fixture.refScene.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.product_quality_assessments WHERE id = ?", fixture.qa.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM radar.los_observations WHERE id = ?", fixture.observation.id()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private ChainFixture persistFullChain(String suffix) {
        Instant t1 = Instant.parse("2023-01-04T08:02:49Z");
        Instant t2 = Instant.parse("2023-01-16T08:02:48Z");
        Instant now = Instant.now();

        PolygonGeometry aoiGeom = PolygonGeometry.fromWkt(MACEIO_AOI_WKT);
        PolygonGeometry burstGeom = PolygonGeometry.fromWkt(BURST_WKT);

        AreaOfInterest aoi = AreaOfInterest.create(
                AoiId.random(),
                OrganizationId.of(DEFAULT_ORG_ID),
                "Maceio Evidence Benchmark " + suffix,
                aoiGeom,
                250.0
        );
        createdAois.add(aoi.getId().value());
        aoiRepository.save(aoi);

        SarSceneEvidence refScene = new SarSceneEvidence(
                UUID.randomUUID(),
                "NASA_ASF",
                "S1A_IW_SLC__1SDV_20230104T080249_" + suffix,
                "SENTINEL-1A",
                "SLC",
                "IW",
                "VV+VH",
                t1,
                t1.plusSeconds(27),
                9,
                OrbitDirection.DESCENDING,
                burstGeom,
                Map.of("granule", "S1A_IW_SLC__1SDV_20230104T080249_20230104T080316_046631_0596C5_604A"),
                "NASA ASF DAAC",
                now,
                now
        );
        createdScenes.add(refScene.id());
        evidenceRepository.saveScene(refScene);

        SarSceneEvidence secScene = new SarSceneEvidence(
                UUID.randomUUID(),
                "NASA_ASF",
                "S1A_IW_SLC__1SDV_20230116T080248_" + suffix,
                "SENTINEL-1A",
                "SLC",
                "IW",
                "VV+VH",
                t2,
                t2.plusSeconds(27),
                9,
                OrbitDirection.DESCENDING,
                burstGeom,
                Map.of("granule", "S1A_IW_SLC__1SDV_20230116T080248_20230116T080315_046806_059CA6_BF75"),
                "NASA ASF DAAC",
                now,
                now
        );
        createdScenes.add(secScene.id());
        evidenceRepository.saveScene(secScene);

        SarBurstEvidence refBurst = new SarBurstEvidence(
                UUID.randomUUID(), refScene.id(), "S1_018319_IW1_20230104T080254_VV_604A-BURST_" + suffix,
                18319, "IW1", "VV", t1.plusSeconds(5), burstGeom, new BigDecimal("100.00"), now
        );
        createdBursts.add(refBurst.id());
        evidenceRepository.saveBurst(refBurst);

        SarBurstEvidence secBurst = new SarBurstEvidence(
                UUID.randomUUID(), secScene.id(), "S1_018319_IW1_20230116T080253_VV_BF75-BURST_" + suffix,
                18319, "IW1", "VV", t2.plusSeconds(5), burstGeom, new BigDecimal("100.00"), now
        );
        createdBursts.add(secBurst.id());
        evidenceRepository.saveBurst(secBurst);

        String jobId = "test-evidence-job-" + suffix + "-" + UUID.randomUUID();
        String idempKey = "idemp-evidence-" + suffix + "-" + UUID.randomUUID();
        TrackedInSarJob job = new TrackedInSarJob(
                jobId, idempKey, "PAR-01__MACEIO", aoi.getId().value().toString(),
                "INSAR_ISCE_BURST", JobStatus.SUCCEEDED, now, null, List.of(), null, null, false, null
        );
        createdJobIds.add(jobId);
        jobTrackingPort.registerOrUpdateJob(job);

        ProcessingRun run = new ProcessingRun(
                UUID.randomUUID(),
                aoi.getId(),
                jobId,
                refScene.id(),
                secScene.id(),
                refBurst.id(),
                secBurst.id(),
                ProcessingRunModality.BURST_INSAR,
                "HYP3_ISCE2",
                "hyp3-isce2:v1.0",
                Map.of("looks", "10x2", "apply_water_mask", true),
                ProcessingRunStatus.COMPLETED,
                idempKey,
                "corr-" + suffix,
                null,
                now,
                now.plusSeconds(120),
                now,
                now
        );
        createdRuns.add(run.id());
        evidenceRepository.saveProcessingRun(run);

        InSarProduct product = new InSarProduct(
                UUID.randomUUID(),
                run.id(),
                InSarProductType.LOS_DISPLACEMENT,
                t1,
                t2,
                MeasurementComponent.LOS,
                "EPSG:32725",
                "mm",
                aoiGeom,
                "v1.0",
                Map.of("pipeline", "hyp3-isce2:v1.0", "burst", "018319"),
                now
        );
        createdProducts.add(product.id());
        evidenceRepository.saveProduct(product);

        ProductArtifact artifact = new ProductArtifact(
                UUID.randomUUID(),
                product.id(),
                "S1_018319_IW1_los_disp.tif",
                ArtifactType.LOS_DISPLACEMENT_GEOTIFF,
                "file:///var/lib/radar/insar-products/PAR-01/S1_018319_IW1_los_disp.tif",
                2_048_576L,
                new Sha256Checksum(SHA_CORR),
                "EPSG:32725",
                -9999.0,
                new BigDecimal("20.000"),
                now
        );
        createdArtifacts.add(artifact.id());
        evidenceRepository.saveArtifact(artifact);

        ProductQualityAssessment qa = new ProductQualityAssessment(
                UUID.randomUUID(),
                product.id(),
                new BigDecimal("0.1800"),
                new BigDecimal("0.9100"),
                new BigDecimal("0.4400"),
                32_000L,
                40_000L,
                new BigDecimal("100.00"),
                true,
                QualityVerdict.ACCEPTED,
                List.of("Descorrelação esperada sobre corpo hídrico da Lagoa Mundaú"),
                List.of("Medição limitada à componente LOS descendente em banda C"),
                "geotools-qa-v1.0",
                now
        );
        createdQa.add(qa.id());
        evidenceRepository.saveQualityAssessment(qa);

        LosObservation observation = new LosObservation(
                UUID.randomUUID(),
                product.id(),
                qa.id(),
                ObservationGeometry.fromWkt("POINT (-35.755 -9.645)"),
                new BigDecimal("-14.2500"),
                LosUnit.MILLIMETERS,
                t1,
                t2,
                MeasurementComponent.LOS,
                Map.of("incidenceAngleDeg", 39.4, "azimuthDeg", -167.2, "orbitDirection", "DESCENDING"),
                new BigDecimal("2.3000"),
                LosUnit.MILLIMETERS,
                now
        );
        createdObservations.add(observation.id());
        evidenceRepository.saveLosObservation(observation);

        TechnicalInterpretation interpretation = new TechnicalInterpretation(
                UUID.randomUUID(),
                observation.id(),
                product.id(),
                qa.id(),
                "Observada variação negativa na linha de visada (afastamento do sensor) sobre alvo urbano em Mutange.",
                "Não representa deslocamento vertical isolado nem classificação automática; requer série temporal para tendência.",
                "Pesquisador Responsável",
                "Especialista InSAR",
                1,
                ReviewStatus.DRAFT,
                now,
                now
        );
        createdInterpretations.add(interpretation.id());
        evidenceRepository.saveTechnicalInterpretation(interpretation);

        return new ChainFixture(aoi, refScene, secScene, refBurst, secBurst, run, product, artifact, qa, observation, interpretation);
    }

    private record ChainFixture(
            AreaOfInterest aoi,
            SarSceneEvidence refScene,
            SarSceneEvidence secScene,
            SarBurstEvidence refBurst,
            SarBurstEvidence secBurst,
            ProcessingRun run,
            InSarProduct product,
            ProductArtifact artifact,
            ProductQualityAssessment qa,
            LosObservation observation,
            TechnicalInterpretation interpretation
    ) {}
}
