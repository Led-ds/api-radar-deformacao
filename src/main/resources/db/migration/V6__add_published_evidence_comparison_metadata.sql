-- ============================================================================
-- RADAR++ - MIGRATION V6: METADADOS ESTRUTURADOS PARA MOTOR DE COMPARAÇÃO
-- Complementa radar.published_evidences (V5) sem editar V1-V5 e sem alterar
-- os textos originais publicados.
-- ============================================================================

ALTER TABLE radar.published_evidences
    ADD COLUMN IF NOT EXISTS measurement_quantity_code VARCHAR(48),
    ADD COLUMN IF NOT EXISTS measurement_direction_code VARCHAR(48),
    ADD COLUMN IF NOT EXISTS unit_dimension_code VARCHAR(48),
    ADD COLUMN IF NOT EXISTS period_start_iso VARCHAR(32),
    ADD COLUMN IF NOT EXISTS period_end_iso VARCHAR(32),
    ADD COLUMN IF NOT EXISTS period_granularity VARCHAR(32),
    ADD COLUMN IF NOT EXISTS reported_area_code VARCHAR(128),
    ADD COLUMN IF NOT EXISTS reported_area_type VARCHAR(32),
    ADD COLUMN IF NOT EXISTS reported_area_confirmation_status VARCHAR(32) NOT NULL DEFAULT 'UNCONFIRMED',
    ADD COLUMN IF NOT EXISTS measurement_reference_id VARCHAR(128),
    ADD COLUMN IF NOT EXISTS sign_convention_status VARCHAR(32) NOT NULL DEFAULT 'UNCONFIRMED',
    ADD COLUMN IF NOT EXISTS sign_convention_polarity VARCHAR(48);

ALTER TABLE radar.published_evidences
    DROP CONSTRAINT IF EXISTS chk_pub_ev_quantity_code,
    ADD CONSTRAINT chk_pub_ev_quantity_code CHECK (
        measurement_quantity_code IS NULL
        OR measurement_quantity_code IN ('CUMULATIVE_DISPLACEMENT', 'ESTIMATED_RATE')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_direction_code,
    ADD CONSTRAINT chk_pub_ev_direction_code CHECK (
        measurement_direction_code IS NULL
        OR measurement_direction_code IN ('LINE_OF_SIGHT', 'PROJECTED_SURFACE_COMPONENT')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_unit_dim_code,
    ADD CONSTRAINT chk_pub_ev_unit_dim_code CHECK (
        unit_dimension_code IS NULL
        OR unit_dimension_code IN ('LENGTH', 'LENGTH_PER_TIME')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_period_granularity,
    ADD CONSTRAINT chk_pub_ev_period_granularity CHECK (
        period_granularity IS NULL
        OR period_granularity IN ('YEAR', 'YEAR_MONTH', 'DATE', 'APPROXIMATE')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_area_type,
    ADD CONSTRAINT chk_pub_ev_area_type CHECK (
        reported_area_type IS NULL
        OR reported_area_type IN ('POINT', 'AREA', 'ZONE', 'UNKNOWN')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_area_conf_status,
    ADD CONSTRAINT chk_pub_ev_area_conf_status CHECK (
        reported_area_confirmation_status IN ('UNCONFIRMED', 'PARTIALLY_DESCRIBED', 'CONFIRMED')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_sign_conv_status,
    ADD CONSTRAINT chk_pub_ev_sign_conv_status CHECK (
        sign_convention_status IN ('CONFIRMED', 'QUALITATIVE_ONLY', 'UNCONFIRMED')
    ),
    DROP CONSTRAINT IF EXISTS chk_pub_ev_sign_conv_polarity,
    ADD CONSTRAINT chk_pub_ev_sign_conv_polarity CHECK (
        sign_convention_polarity IS NULL
        OR sign_convention_polarity IN (
            'AWAY_FROM_SENSOR_NEGATIVE',
            'AWAY_FROM_SENSOR_POSITIVE',
            'SUBSIDENCE_NEGATIVE',
            'SUBSIDENCE_POSITIVE',
            'UNSPECIFIED'
        )
    );
