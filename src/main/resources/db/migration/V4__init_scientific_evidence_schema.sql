-- ============================================================================
-- RADAR++ - MIGRATION V4: MODELO DE EVIDÊNCIAS CIENTÍFICAS RASTREÁVEIS
-- Benchmark 01 - Maceió | PostGIS 3.4 / PostgreSQL 16
-- Cadeia: AOI -> sar_scenes/sar_bursts -> processing_runs -> insar_products/product_artifacts
--         -> product_quality_assessments -> los_observations -> technical_interpretations
-- ============================================================================

-- 1. CENAS SAR (METADADOS ORBITAIS, GEOMÉTRICOS E DE PROVENIÊNCIA)
CREATE TABLE IF NOT EXISTS radar.sar_scenes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    provider VARCHAR(64) NOT NULL,
    external_scene_id VARCHAR(180) NOT NULL,
    sensor VARCHAR(64) NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    beam_mode VARCHAR(16) NOT NULL,
    polarization VARCHAR(32) NOT NULL,
    acquisition_start TIMESTAMPTZ NOT NULL,
    acquisition_end TIMESTAMPTZ NOT NULL,
    relative_orbit INTEGER NOT NULL,
    orbit_direction VARCHAR(16) NOT NULL,
    footprint_wgs84 GEOMETRY(Polygon, 4326) NOT NULL,
    source_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    provenance_source VARCHAR(160) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_sar_scenes_provider_external_id UNIQUE (provider, external_scene_id),
    CONSTRAINT chk_sar_scenes_acq_window CHECK (acquisition_end >= acquisition_start),
    CONSTRAINT chk_sar_scenes_rel_orbit CHECK (relative_orbit > 0),
    CONSTRAINT chk_sar_scenes_orbit_dir CHECK (orbit_direction IN ('ASCENDING', 'DESCENDING')),
    CONSTRAINT chk_sar_scenes_valid_geom CHECK (ST_IsValid(footprint_wgs84))
);

CREATE INDEX IF NOT EXISTS idx_sar_scenes_footprint_gist
    ON radar.sar_scenes USING GIST (footprint_wgs84);

CREATE INDEX IF NOT EXISTS idx_sar_scenes_sensor_orbit_acq
    ON radar.sar_scenes (sensor, relative_orbit, orbit_direction, acquisition_start);

-- 2. BURSTS ELEMENTARES (SUBSWATHS ASSOCIADOS À CENA SAR)
CREATE TABLE IF NOT EXISTS radar.sar_bursts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    sar_scene_id UUID NOT NULL REFERENCES radar.sar_scenes(id) ON DELETE RESTRICT,
    external_burst_id VARCHAR(180) NOT NULL,
    relative_burst_id INTEGER NOT NULL,
    subswath VARCHAR(8) NOT NULL,
    polarization VARCHAR(16) NOT NULL,
    acquisition_time TIMESTAMPTZ NOT NULL,
    footprint_wgs84 GEOMETRY(Polygon, 4326) NOT NULL,
    nominal_aoi_coverage_pct NUMERIC(5,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_sar_bursts_scene_external_id UNIQUE (sar_scene_id, external_burst_id),
    CONSTRAINT chk_sar_bursts_rel_id CHECK (relative_burst_id > 0),
    CONSTRAINT chk_sar_bursts_cov_pct CHECK (
        nominal_aoi_coverage_pct IS NULL
        OR (nominal_aoi_coverage_pct >= 0 AND nominal_aoi_coverage_pct <= 100)
    ),
    CONSTRAINT chk_sar_bursts_valid_geom CHECK (ST_IsValid(footprint_wgs84))
);

CREATE INDEX IF NOT EXISTS idx_sar_bursts_scene_id
    ON radar.sar_bursts (sar_scene_id);

CREATE INDEX IF NOT EXISTS idx_sar_bursts_rel_subswath
    ON radar.sar_bursts (relative_burst_id, subswath, polarization);

CREATE INDEX IF NOT EXISTS idx_sar_bursts_footprint_gist
    ON radar.sar_bursts USING GIST (footprint_wgs84);

-- 3. EXECUÇÕES DE PROCESSAMENTO (RASTREABILIDADE TÉCNICA SEM IMPLICAR APROVAÇÃO CIENTÍFICA)
CREATE TABLE IF NOT EXISTS radar.processing_runs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    aoi_id UUID NOT NULL REFERENCES radar.areas_of_interest(id) ON DELETE RESTRICT,
    insar_job_id VARCHAR(160) REFERENCES radar.insar_jobs(job_id) ON DELETE RESTRICT,
    reference_scene_id UUID NOT NULL REFERENCES radar.sar_scenes(id) ON DELETE RESTRICT,
    secondary_scene_id UUID NOT NULL REFERENCES radar.sar_scenes(id) ON DELETE RESTRICT,
    reference_burst_id UUID REFERENCES radar.sar_bursts(id) ON DELETE RESTRICT,
    secondary_burst_id UUID REFERENCES radar.sar_bursts(id) ON DELETE RESTRICT,
    modality VARCHAR(32) NOT NULL,
    pipeline_name VARCHAR(80) NOT NULL,
    pipeline_version VARCHAR(64) NOT NULL,
    parameters_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    run_status VARCHAR(32) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    correlation_id VARCHAR(128) NOT NULL,
    failure_reason TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_processing_runs_idempotency UNIQUE (idempotency_key),
    CONSTRAINT chk_processing_runs_distinct_scenes CHECK (reference_scene_id <> secondary_scene_id),
    CONSTRAINT chk_processing_runs_burst_pair CHECK (
        (reference_burst_id IS NULL AND secondary_burst_id IS NULL)
        OR (
            reference_burst_id IS NOT NULL
            AND secondary_burst_id IS NOT NULL
            AND reference_burst_id <> secondary_burst_id
        )
    ),
    CONSTRAINT chk_processing_runs_modality CHECK (modality IN ('BURST_INSAR', 'MULTI_BURST', 'FULL_SCENE')),
    CONSTRAINT chk_processing_runs_status CHECK (run_status IN ('PLANNED', 'QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')),
    CONSTRAINT chk_processing_runs_timestamps CHECK (
        completed_at IS NULL OR started_at IS NULL OR completed_at >= started_at
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_processing_runs_insar_job_id
    ON radar.processing_runs (insar_job_id)
    WHERE insar_job_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_processing_runs_aoi_created
    ON radar.processing_runs (aoi_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_processing_runs_correlation
    ON radar.processing_runs (correlation_id);

-- 4. PRODUTOS INSAR GERADOS PELA EXECUÇÃO
CREATE TABLE IF NOT EXISTS radar.insar_products (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    processing_run_id UUID NOT NULL REFERENCES radar.processing_runs(id) ON DELETE RESTRICT,
    product_type VARCHAR(48) NOT NULL,
    temporal_start TIMESTAMPTZ NOT NULL,
    temporal_end TIMESTAMPTZ NOT NULL,
    measurement_component VARCHAR(32) NOT NULL,
    crs VARCHAR(64) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    coverage_wgs84 GEOMETRY(Polygon, 4326) NOT NULL,
    product_version VARCHAR(32) NOT NULL,
    provenance_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_insar_products_run_type_ver UNIQUE (processing_run_id, product_type, product_version),
    CONSTRAINT chk_insar_products_temporal CHECK (temporal_end > temporal_start),
    CONSTRAINT chk_insar_products_type CHECK (
        product_type IN ('UNWRAPPED_PHASE', 'COHERENCE', 'LOS_DISPLACEMENT', 'WRAPPED_PHASE', 'WATER_MASK', 'INCIDENCE_ANGLE')
    ),
    CONSTRAINT chk_insar_products_component CHECK (
        measurement_component IN ('LOS', 'PHASE_RAD', 'COHERENCE_INDEX', 'MASK', 'GEOMETRY')
    ),
    CONSTRAINT chk_insar_products_valid_geom CHECK (ST_IsValid(coverage_wgs84))
);

CREATE INDEX IF NOT EXISTS idx_insar_products_run_id
    ON radar.insar_products (processing_run_id);

CREATE INDEX IF NOT EXISTS idx_insar_products_coverage_gist
    ON radar.insar_products USING GIST (coverage_wgs84);

-- 5. ARTEFATOS DE PRODUTO (METADADOS E CHECKSUM SHA-256; SEM BINÁRIO NO BANCO)
CREATE TABLE IF NOT EXISTS radar.product_artifacts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    insar_product_id UUID NOT NULL REFERENCES radar.insar_products(id) ON DELETE RESTRICT,
    artifact_name VARCHAR(255) NOT NULL,
    artifact_type VARCHAR(48) NOT NULL,
    storage_uri TEXT NOT NULL,
    size_bytes BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    crs VARCHAR(64),
    nodata_value DOUBLE PRECISION,
    spatial_resolution_m NUMERIC(10,3),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_product_artifacts_product_name UNIQUE (insar_product_id, artifact_name),
    CONSTRAINT chk_product_artifacts_size CHECK (size_bytes > 0),
    CONSTRAINT chk_product_artifacts_sha256 CHECK (checksum_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_product_artifacts_res CHECK (spatial_resolution_m IS NULL OR spatial_resolution_m > 0)
);

CREATE INDEX IF NOT EXISTS idx_product_artifacts_product_id
    ON radar.product_artifacts (insar_product_id);

CREATE INDEX IF NOT EXISTS idx_product_artifacts_checksum
    ON radar.product_artifacts (checksum_sha256);

-- 6. AVALIAÇÃO DE QUALIDADE E PROVENIÊNCIA (SEPARADA DE OBSERVAÇÃO E INTERPRETAÇÃO)
CREATE TABLE IF NOT EXISTS radar.product_quality_assessments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    insar_product_id UUID NOT NULL REFERENCES radar.insar_products(id) ON DELETE RESTRICT,
    coherence_min NUMERIC(6,4) NOT NULL,
    coherence_max NUMERIC(6,4) NOT NULL,
    coherence_mean NUMERIC(6,4) NOT NULL,
    valid_pixels BIGINT NOT NULL,
    total_pixels BIGINT NOT NULL,
    aoi_coverage_pct NUMERIC(5,2) NOT NULL,
    phase_integrity_valid BOOLEAN NOT NULL,
    qa_verdict VARCHAR(32) NOT NULL,
    warnings_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    limitations_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    rule_version VARCHAR(64) NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_pqa_id_product UNIQUE (id, insar_product_id),
    CONSTRAINT chk_pqa_coherence_bounds CHECK (
        coherence_min >= 0 AND coherence_min <= 1
        AND coherence_max >= 0 AND coherence_max <= 1
        AND coherence_mean >= 0 AND coherence_mean <= 1
        AND coherence_min <= coherence_mean
        AND coherence_mean <= coherence_max
    ),
    CONSTRAINT chk_pqa_pixels CHECK (
        total_pixels > 0 AND valid_pixels >= 0 AND valid_pixels <= total_pixels
    ),
    CONSTRAINT chk_pqa_coverage CHECK (aoi_coverage_pct >= 0 AND aoi_coverage_pct <= 100),
    CONSTRAINT chk_pqa_verdict CHECK (
        qa_verdict IN ('ACCEPTED', 'ACCEPTABLE_WITH_RESERVATIONS', 'REJECTED')
    )
);

CREATE INDEX IF NOT EXISTS idx_pqa_product_assessed
    ON radar.product_quality_assessments (insar_product_id, assessed_at DESC);

-- 7. OBSERVAÇÕES LOS (MEDIÇÃO NA LINHA DE VISADA COM INCERTEZA; SEM RISCO/VERTICAL)
CREATE TABLE IF NOT EXISTS radar.los_observations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    insar_product_id UUID NOT NULL,
    quality_assessment_id UUID NOT NULL,
    location_wgs84 GEOMETRY(Geometry, 4326) NOT NULL,
    los_value NUMERIC(12,4) NOT NULL,
    unit VARCHAR(16) NOT NULL,
    observation_start TIMESTAMPTZ NOT NULL,
    observation_end TIMESTAMPTZ NOT NULL,
    measurement_component VARCHAR(16) NOT NULL DEFAULT 'LOS',
    acquisition_geometry_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    uncertainty_value NUMERIC(12,4) NOT NULL,
    uncertainty_unit VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_los_obs_id_product_qa UNIQUE (id, insar_product_id, quality_assessment_id),
    CONSTRAINT fk_los_obs_product FOREIGN KEY (insar_product_id)
        REFERENCES radar.insar_products(id) ON DELETE RESTRICT,
    CONSTRAINT fk_los_obs_qa_product FOREIGN KEY (quality_assessment_id, insar_product_id)
        REFERENCES radar.product_quality_assessments(id, insar_product_id) ON DELETE RESTRICT,
    CONSTRAINT chk_los_obs_component CHECK (measurement_component = 'LOS'),
    CONSTRAINT chk_los_obs_unit CHECK (unit IN ('mm', 'cm', 'rad', 'mm/yr')),
    CONSTRAINT chk_los_obs_period CHECK (observation_end > observation_start),
    CONSTRAINT chk_los_obs_uncertainty CHECK (uncertainty_value >= 0),
    CONSTRAINT chk_los_obs_valid_geom CHECK (
        ST_IsValid(location_wgs84) AND GeometryType(location_wgs84) IN ('POINT', 'POLYGON')
    )
);

CREATE INDEX IF NOT EXISTS idx_los_obs_product_qa
    ON radar.los_observations (insar_product_id, quality_assessment_id);

CREATE INDEX IF NOT EXISTS idx_los_obs_location_gist
    ON radar.los_observations USING GIST (location_wgs84);

-- 8. INTERPRETAÇÕES TÉCNICAS (PARECER DE ESPECIALISTA VERSIONADO E SEPARADO DA MEDIÇÃO)
CREATE TABLE IF NOT EXISTS radar.technical_interpretations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    los_observation_id UUID NOT NULL,
    insar_product_id UUID NOT NULL,
    quality_assessment_id UUID NOT NULL,
    conclusion_text TEXT NOT NULL,
    caveats_text TEXT NOT NULL,
    author_name VARCHAR(160) NOT NULL,
    author_role VARCHAR(100),
    interpretation_version INTEGER NOT NULL DEFAULT 1,
    review_status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tech_interp_chain FOREIGN KEY (los_observation_id, insar_product_id, quality_assessment_id)
        REFERENCES radar.los_observations(id, insar_product_id, quality_assessment_id) ON DELETE RESTRICT,
    CONSTRAINT uq_tech_interp_obs_version UNIQUE (los_observation_id, interpretation_version),
    CONSTRAINT chk_tech_interp_version CHECK (interpretation_version >= 1),
    CONSTRAINT chk_tech_interp_status CHECK (
        review_status IN ('DRAFT', 'UNDER_REVIEW', 'REVIEWED', 'SUPERSEDED')
    ),
    CONSTRAINT chk_tech_interp_nonblank CHECK (
        length(btrim(conclusion_text)) > 0
        AND length(btrim(caveats_text)) > 0
        AND length(btrim(author_name)) > 0
    )
);

CREATE INDEX IF NOT EXISTS idx_tech_interp_obs_id
    ON radar.technical_interpretations (los_observation_id);

CREATE INDEX IF NOT EXISTS idx_tech_interp_product_qa
    ON radar.technical_interpretations (insar_product_id, quality_assessment_id);
