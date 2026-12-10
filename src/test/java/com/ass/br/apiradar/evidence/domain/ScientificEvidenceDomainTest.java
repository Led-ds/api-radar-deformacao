package com.ass.br.apiradar.evidence.domain;

import com.ass.br.apiradar.evidence.domain.model.*;
import com.ass.br.apiradar.shared.domain.exceptions.InvalidGeometryException;
import com.ass.br.apiradar.shared.domain.model.AoiId;
import com.ass.br.apiradar.shared.domain.model.PolygonGeometry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Fase 4 — Testes de Invariantes do Domínio de Evidências Científicas")
class ScientificEvidenceDomainTest {

    private static final String VALID_POLYGON_WKT =
            "POLYGON ((-35.795 -9.680, -35.710 -9.680, -35.710 -9.600, -35.795 -9.600, -35.795 -9.680))";
    private static final String VALID_SHA256 =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    @DisplayName("Deve normalizar SHA-256 maiúsculo e rejeitar digest malformado")
    void shouldValidateSha256Checksum() {
        Sha256Checksum normalized = new Sha256Checksum(VALID_SHA256.toUpperCase());
        assertEquals(VALID_SHA256, normalized.value());

        assertThrows(IllegalArgumentException.class, () -> new Sha256Checksum("abc123"));
        assertThrows(IllegalArgumentException.class, () -> new Sha256Checksum("z".repeat(64)));
    }

    @Test
    @DisplayName("Deve aceitar Point e Polygon WGS84 válidos em ObservationGeometry e rejeitar LineString")
    void shouldValidateObservationGeometry() {
        ObservationGeometry point = ObservationGeometry.fromWkt("POINT (-35.755 -9.645)");
        assertEquals(4326, point.jtsGeometry().getSRID());

        ObservationGeometry polygon = ObservationGeometry.fromWkt(VALID_POLYGON_WKT);
        assertEquals(4326, polygon.jtsGeometry().getSRID());

        assertThrows(InvalidGeometryException.class,
                () -> ObservationGeometry.fromWkt("LINESTRING (-35.75 -9.64, -35.74 -9.63)"));
        assertThrows(InvalidGeometryException.class,
                () -> ObservationGeometry.fromWkt("POINT (200.0 -9.64)"));
    }

    @Test
    @DisplayName("Deve validar janela de aquisição e órbita positiva na cena SAR e cobertura do burst")
    void shouldValidateSceneAndBurstInvariants() {
        Instant t1 = Instant.parse("2023-01-04T08:02:49Z");
        Instant t2 = Instant.parse("2023-01-04T08:03:16Z");
        PolygonGeometry geom = PolygonGeometry.fromWkt(VALID_POLYGON_WKT);

        assertThrows(IllegalArgumentException.class, () -> new SarSceneEvidence(
                UUID.randomUUID(), "NASA_ASF", "SCENE_1", "SENTINEL-1A", "SLC", "IW", "VV+VH",
                t2, t1, 9, OrbitDirection.DESCENDING, geom, Map.of(), "ASF DAAC", t2, t2
        ));

        assertThrows(IllegalArgumentException.class, () -> new SarSceneEvidence(
                UUID.randomUUID(), "NASA_ASF", "SCENE_1", "SENTINEL-1A", "SLC", "IW", "VV+VH",
                t1, t2, 0, OrbitDirection.DESCENDING, geom, Map.of(), "ASF DAAC", t2, t2
        ));

        assertThrows(IllegalArgumentException.class, () -> new SarBurstEvidence(
                UUID.randomUUID(), UUID.randomUUID(), "BURST_1", 18319, "IW1", "VV",
                t1, geom, new BigDecimal("100.01"), t2
        ));
    }

    @Test
    @DisplayName("Deve exigir cenas distintas e par consistente de bursts em ProcessingRun")
    void shouldValidateProcessingRunInvariants() {
        UUID sceneId = UUID.randomUUID();
        UUID burstId = UUID.randomUUID();
        Instant now = Instant.now();

        assertThrows(IllegalArgumentException.class, () -> new ProcessingRun(
                UUID.randomUUID(), AoiId.random(), null, sceneId, sceneId, null, null,
                ProcessingRunModality.BURST_INSAR, "ISCE2", "1.0", Map.of(),
                ProcessingRunStatus.PLANNED, "idemp-1", "corr-1", null, null, null, now, now
        ));

        assertThrows(IllegalArgumentException.class, () -> new ProcessingRun(
                UUID.randomUUID(), AoiId.random(), null, sceneId, UUID.randomUUID(), burstId, null,
                ProcessingRunModality.BURST_INSAR, "ISCE2", "1.0", Map.of(),
                ProcessingRunStatus.PLANNED, "idemp-2", "corr-2", null, null, null, now, now
        ));

        assertThrows(IllegalArgumentException.class, () -> new ProcessingRun(
                UUID.randomUUID(), AoiId.random(), null, sceneId, UUID.randomUUID(), burstId, burstId,
                ProcessingRunModality.BURST_INSAR, "ISCE2", "1.0", Map.of(),
                ProcessingRunStatus.PLANNED, "idemp-3", "corr-3", null, null, null, now, now
        ));
    }

    @Test
    @DisplayName("Deve validar limites físicos de QA, ProductArtifact, LosObservation e imutabilidade na interpretação técnica")
    void shouldValidateQaLosAndInterpretationSeparation() {
        UUID productId = UUID.randomUUID();
        UUID qaId = UUID.randomUUID();
        Instant start = Instant.parse("2023-01-04T08:02:49Z");
        Instant end = Instant.parse("2023-01-16T08:02:48Z");

        assertThrows(IllegalArgumentException.class, () -> new ProductArtifact(
                UUID.randomUUID(), productId, "corr.tif", ArtifactType.COHERENCE_GEOTIFF,
                "/data/corr.tif", 0L, new Sha256Checksum(VALID_SHA256), "EPSG:32725", null,
                new BigDecimal("20.000"), end
        ));

        assertThrows(IllegalArgumentException.class, () -> new ProductQualityAssessment(
                qaId, productId, new BigDecimal("0.60"), new BigDecimal("0.80"), new BigDecimal("0.40"),
                100L, 200L, new BigDecimal("100.00"), true, QualityVerdict.ACCEPTED,
                List.of(), List.of(), "qa-v1", end
        ));

        assertThrows(IllegalArgumentException.class, () -> new ProductQualityAssessment(
                qaId, productId, new BigDecimal("0.10"), new BigDecimal("0.80"), new BigDecimal("0.45"),
                201L, 200L, new BigDecimal("100.00"), true, QualityVerdict.ACCEPTED,
                List.of(), List.of(), "qa-v1", end
        ));

        assertThrows(IllegalArgumentException.class, () -> new LosObservation(
                UUID.randomUUID(), productId, qaId, ObservationGeometry.fromWkt("POINT (-35.755 -9.645)"),
                new BigDecimal("-12.40"), LosUnit.MILLIMETERS, start, end,
                MeasurementComponent.PHASE_RAD, Map.of("track", 9),
                new BigDecimal("2.10"), LosUnit.MILLIMETERS, end
        ));

        LosObservation obs = new LosObservation(
                UUID.randomUUID(), productId, qaId, ObservationGeometry.fromWkt("POINT (-35.755 -9.645)"),
                new BigDecimal("-12.4000"), LosUnit.MILLIMETERS, start, end,
                MeasurementComponent.LOS, Map.of("relativeOrbit", 9, "orbitDirection", "DESCENDING"),
                new BigDecimal("2.1000"), LosUnit.MILLIMETERS, end
        );

        TechnicalInterpretation v1 = new TechnicalInterpretation(
                UUID.randomUUID(), obs.id(), productId, qaId,
                "Sinal de afastamento na linha de visada coerente com subsidência local.",
                "Medição restrita à geometria LOS descendente; não representa vetor vertical isolado.",
                "Especialista InSAR", "Geofísico", 1, ReviewStatus.REVIEWED, end, end
        );

        TechnicalInterpretation v2 = v1.nextVersion(
                UUID.randomUUID(),
                "Revisão após verificação de coerência sazonal.",
                "Mantida restrição de componente LOS sem conversão vertical.",
                "Especialista InSAR", "Geofísico", end.plusSeconds(60)
        );

        assertEquals(2, v2.interpretationVersion());
        assertEquals(ReviewStatus.DRAFT, v2.reviewStatus());
        assertEquals(new BigDecimal("-12.4000"), obs.losValue());
    }
}
