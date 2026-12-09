-- ============================================================================
-- RADAR++ - MIGRATION V5: EVIDÊNCIAS PUBLICADAS EXTERNAS (GRUPO A)
-- Separação explícita de resultados produzidos pelo Radar++ (Grupo B, V4).
-- Não cria cena SAR, par InSAR, job, produto processado ou QA fictício.
-- ============================================================================

CREATE TABLE IF NOT EXISTS radar.published_evidences (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    evidence_origin VARCHAR(48) NOT NULL DEFAULT 'EXTERNAL_PUBLISHED_EVIDENCE',
    bibliographic_reference VARCHAR(300) NOT NULL,
    source_url TEXT NOT NULL,
    source_location VARCHAR(255) NOT NULL,
    spatial_scope_text VARCHAR(255) NOT NULL,
    reported_point_or_area VARCHAR(255) NOT NULL,
    sensor_platform VARCHAR(200),
    quantity_measured VARCHAR(200) NOT NULL,
    measurement_direction VARCHAR(120) NOT NULL,
    reported_value_summary TEXT NOT NULL,
    unit VARCHAR(48) NOT NULL,
    observation_period VARCHAR(160) NOT NULL,
    sign_convention TEXT NOT NULL,
    spatial_reference TEXT NOT NULL,
    spatial_reference_status VARCHAR(48) NOT NULL DEFAULT 'UNCONFIRMED',
    observations_and_limitations TEXT NOT NULL,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_pub_ev_origin CHECK (evidence_origin = 'EXTERNAL_PUBLISHED_EVIDENCE'),
    CONSTRAINT chk_pub_ev_source_url CHECK (source_url ~ '^https?://'),
    CONSTRAINT chk_pub_ev_spatial_ref_status CHECK (
        spatial_reference_status IN ('UNCONFIRMED', 'PARTIALLY_DESCRIBED', 'CONFIRMED')
    ),
    CONSTRAINT chk_pub_ev_nonblank CHECK (
        length(btrim(bibliographic_reference)) > 0
        AND length(btrim(source_location)) > 0
        AND length(btrim(spatial_scope_text)) > 0
        AND length(btrim(reported_point_or_area)) > 0
        AND length(btrim(quantity_measured)) > 0
        AND length(btrim(measurement_direction)) > 0
        AND length(btrim(reported_value_summary)) > 0
        AND length(btrim(unit)) > 0
        AND length(btrim(observation_period)) > 0
        AND length(btrim(sign_convention)) > 0
        AND length(btrim(spatial_reference)) > 0
        AND length(btrim(observations_and_limitations)) > 0
    )
);

CREATE INDEX IF NOT EXISTS idx_pub_ev_registered_at
    ON radar.published_evidences (registered_at ASC);

CREATE INDEX IF NOT EXISTS idx_pub_ev_bib_ref
    ON radar.published_evidences (bibliographic_reference);

CREATE TABLE IF NOT EXISTS radar.published_evidence_observations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    published_evidence_id UUID NOT NULL REFERENCES radar.published_evidences(id) ON DELETE RESTRICT,
    display_order INTEGER NOT NULL DEFAULT 1,
    value_text VARCHAR(160) NOT NULL,
    unit VARCHAR(48) NOT NULL,
    period_text VARCHAR(160) NOT NULL,
    notes TEXT,
    CONSTRAINT uq_pub_ev_obs_order UNIQUE (published_evidence_id, display_order),
    CONSTRAINT chk_pub_ev_obs_order CHECK (display_order >= 1),
    CONSTRAINT chk_pub_ev_obs_nonblank CHECK (
        length(btrim(value_text)) > 0
        AND length(btrim(unit)) > 0
        AND length(btrim(period_text)) > 0
    )
);

CREATE INDEX IF NOT EXISTS idx_pub_ev_obs_evidence_order
    ON radar.published_evidence_observations (published_evidence_id, display_order);
