-- ============================================================================
-- RADAR++ - MIGRATION V7: HISTÓRICO IMUTÁVEL DE COMPARAÇÕES PUBLICADAS
-- Armazena o snapshot completo das análises e decisões para reencontro e
-- reemissão do PDF sem armazenar binários e sem depender dos dados atuais.
-- Preserva integralmente V1–V6.
-- ============================================================================

CREATE TABLE IF NOT EXISTS radar.published_evidence_comparison_analyses (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id UUID NOT NULL,
    analyzed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    title VARCHAR(255) NOT NULL,
    region_summary TEXT NOT NULL,
    left_evidence_id UUID NOT NULL,
    right_evidence_id UUID NOT NULL,
    left_bibliographic_reference VARCHAR(300) NOT NULL,
    right_bibliographic_reference VARCHAR(300) NOT NULL,
    classification VARCHAR(64) NOT NULL,
    rule_version VARCHAR(80) NOT NULL,
    assessment_fingerprint VARCHAR(64) NOT NULL,
    evaluation_execution_key VARCHAR(128) NOT NULL,
    previous_analysis_id UUID REFERENCES radar.published_evidence_comparison_analyses(id) ON DELETE RESTRICT,
    snapshot_payload JSONB NOT NULL,
    CONSTRAINT uq_pub_ev_comp_analysis_exec UNIQUE (organization_id, evaluation_execution_key),
    CONSTRAINT chk_pub_ev_comp_analysis_distinct_pair CHECK (left_evidence_id <> right_evidence_id),
    CONSTRAINT chk_pub_ev_comp_analysis_classification CHECK (
        classification IN (
            'NOT_DIRECTLY_COMPARABLE',
            'INSUFFICIENT_DATA',
            'COMPARABLE_UNDER_RECORDED_CONDITIONS'
        )
    ),
    CONSTRAINT chk_pub_ev_comp_analysis_nonblank CHECK (
        length(btrim(title)) > 0
        AND length(btrim(region_summary)) > 0
        AND length(btrim(left_bibliographic_reference)) > 0
        AND length(btrim(right_bibliographic_reference)) > 0
        AND length(btrim(rule_version)) > 0
        AND length(btrim(assessment_fingerprint)) = 64
        AND length(btrim(evaluation_execution_key)) > 0
    )
);

CREATE INDEX IF NOT EXISTS idx_pub_ev_comp_analysis_org_analyzed
    ON radar.published_evidence_comparison_analyses (organization_id, analyzed_at DESC, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_pub_ev_comp_analysis_prev
    ON radar.published_evidence_comparison_analyses (previous_analysis_id)
    WHERE previous_analysis_id IS NOT NULL;
