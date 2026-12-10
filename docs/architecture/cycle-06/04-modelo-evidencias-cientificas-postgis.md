# Radar++ — Ciclo 6.3 (Fase 4): Modelo de Evidências Científicas Rastreáveis no PostGIS

**Documento:** `04-modelo-evidencias-cientificas-postgis.md`  
**Benchmark Alvo:** Scientific Benchmark 01 — Maceió  
**Migration:** `V4__init_scientific_evidence_schema.sql` (schema `radar`)  
**Módulo Hexagonal:** `com.ass.br.apiradar.evidence`  

---

## 1. Visão Geral e Cadeia Rastreável

O Radar++ evolui para uma plataforma de evidências InSAR rastreáveis segundo o fluxo canônico:

```text
AOI (radar.areas_of_interest)
  → Cena SAR / Burst (radar.sar_scenes / radar.sar_bursts)
  → Execução de Processamento (radar.processing_runs [+ opcional radar.insar_jobs])
  → Produto InSAR / Artefato (radar.insar_products / radar.product_artifacts)
  → Avaliação de Qualidade e Proveniência (radar.product_quality_assessments)
  → Observação LOS (radar.los_observations)
  → Interpretação Técnica (radar.technical_interpretations)
```

Cada etapa possui registro próprio e imutabilidade semântica das camadas anteriores: **execução não equivale a aprovação científica**, **QA é separado da medição**, e **interpretação técnica é versionada sem alterar medições LOS nem métricas de QA**.

---

## 2. Dicionário de Entidades da Migration `V4`

### 2.1 `radar.sar_scenes`
- **Finalidade:** Persistir metadados orbitais, temporais, geométricos e de proveniência de cenas SAR.
- **Chaves e unicidade:** `id` (UUID PK); `UNIQUE (provider, external_scene_id)`.
- **Colunas principais:** `provider`, `external_scene_id`, `sensor`, `product_type`, `beam_mode`, `polarization`, `acquisition_start`, `acquisition_end`, `relative_orbit`, `orbit_direction`, `footprint_wgs84` (`GEOMETRY(Polygon, 4326)`), `source_metadata` (`JSONB`), `provenance_source`.
- **Invariantes DB:** `acquisition_end >= acquisition_start`, `relative_orbit > 0`, `orbit_direction IN ('ASCENDING', 'DESCENDING')`, `ST_IsValid(footprint_wgs84)`.
- **Índices:** `idx_sar_scenes_footprint_gist` (`GIST`), `idx_sar_scenes_sensor_orbit_acq`.

### 2.2 `radar.sar_bursts`
- **Finalidade:** Registrar bursts elementares vinculados a uma cena SAR e sua cobertura nominal.
- **Chaves e unicidade:** `id` (UUID PK); `sar_scene_id` → `radar.sar_scenes(id) ON DELETE RESTRICT`; `UNIQUE (sar_scene_id, external_burst_id)`.
- **Colunas principais:** `external_burst_id`, `relative_burst_id`, `subswath`, `polarization`, `acquisition_time`, `footprint_wgs84` (`GEOMETRY(Polygon, 4326)`), `nominal_aoi_coverage_pct` (`NUMERIC(5,2)`).
- **Invariantes DB:** `relative_burst_id > 0`, `nominal_aoi_coverage_pct` nulo ou em `[0, 100]`, `ST_IsValid(footprint_wgs84)`.
- **Índices:** `idx_sar_bursts_scene_id`, `idx_sar_bursts_rel_subswath`, `idx_sar_bursts_footprint_gist` (`GIST`).

### 2.3 `radar.processing_runs`
- **Finalidade:** Registrar execuções de processamento com versão de pipeline, parâmetros e correlação rastreável, ligando AOI, cenas/bursts e opcionalmente `radar.insar_jobs`.
- **Chaves e unicidade:** `id` (UUID PK); FKs `ON DELETE RESTRICT` para `areas_of_interest(id)`, `insar_jobs(job_id)` (nullable), `sar_scenes(id)` (`reference_scene_id`, `secondary_scene_id`), `sar_bursts(id)` (`reference_burst_id`, `secondary_burst_id`); `UNIQUE (idempotency_key)`; índice único parcial `uq_processing_runs_insar_job_id` quando `insar_job_id IS NOT NULL`.
- **Invariantes DB:** `reference_scene_id <> secondary_scene_id`, bursts ambos nulos ou ambos preenchidos e distintos, `modality IN ('BURST_INSAR', 'MULTI_BURST', 'FULL_SCENE')`, `run_status IN ('PLANNED', 'QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')`, `completed_at >= started_at` quando ambos presentes.

### 2.4 `radar.insar_products`
- **Finalidade:** Catalogar produtos interferométricos gerados por um `processing_run`, explicitando tipo, período temporal, componente de medição, CRS, unidade, cobertura e proveniência.
- **Chaves e unicidade:** `id` (UUID PK); `processing_run_id` → `radar.processing_runs(id) ON DELETE RESTRICT`; `UNIQUE (processing_run_id, product_type, product_version)`.
- **Invariantes DB:** `temporal_end > temporal_start`, `product_type` e `measurement_component` restritos aos valores científicos permitidos, `ST_IsValid(coverage_wgs84)`.
- **Índices:** `idx_insar_products_run_id`, `idx_insar_products_coverage_gist` (`GIST`).

### 2.5 `radar.product_artifacts`
- **Finalidade:** Referenciar artefatos físicos externos (GeoTIFF, JSON, PNG, ZIP) com tamanho, URI, CRS, `nodata_value`, resolução espacial e checksum SHA-256. **Nenhum binário é armazenado no banco.**
- **Chaves e unicidade:** `id` (UUID PK); `insar_product_id` → `radar.insar_products(id) ON DELETE RESTRICT`; `UNIQUE (insar_product_id, artifact_name)`.
- **Invariantes DB:** `size_bytes > 0`, `checksum_sha256 ~ '^[0-9a-f]{64}$'` (`VARCHAR(64)`), `spatial_resolution_m > 0` quando informado.
- **Índices:** `idx_product_artifacts_product_id`, `idx_product_artifacts_checksum`.

### 2.6 `radar.product_quality_assessments`
- **Finalidade:** Persistir avaliação objetiva de qualidade geodésica e limitações de um produto InSAR.
- **Chaves e unicidade:** `id` (UUID PK); `insar_product_id` → `radar.insar_products(id) ON DELETE RESTRICT`; `UNIQUE (id, insar_product_id)` para garantir integridade composta em `los_observations`.
- **Invariantes DB:** `0 <= coherence_min <= coherence_mean <= coherence_max <= 1`, `total_pixels > 0`, `0 <= valid_pixels <= total_pixels`, `0 <= aoi_coverage_pct <= 100`, `qa_verdict IN ('ACCEPTED', 'ACCEPTABLE_WITH_RESERVATIONS', 'REJECTED')`.

### 2.7 `radar.los_observations`
- **Finalidade:** Registrar medições quantitativas na Linha de Visada (`LOS`) com localização (`POINT` ou `POLYGON` em EPSG:4326), período, geometria de aquisição e incerteza explícita.
- **Chaves e integridade composta:** `id` (UUID PK); `fk_los_obs_product` → `insar_products(id)`; `fk_los_obs_qa_product` (`quality_assessment_id, insar_product_id`) → `product_quality_assessments(id, insar_product_id)`, impedindo vincular uma observação a um QA de outro produto; `UNIQUE (id, insar_product_id, quality_assessment_id)`; todas com `ON DELETE RESTRICT`.
- **Invariantes DB:** `measurement_component = 'LOS'`, `unit IN ('mm', 'cm', 'rad', 'mm/yr')`, `observation_end > observation_start`, `uncertainty_value >= 0`, `ST_IsValid(location_wgs84) AND GeometryType(location_wgs84) IN ('POINT', 'POLYGON')`.

### 2.8 `radar.technical_interpretations`
- **Finalidade:** Registrar conclusões e ressalvas de especialistas versionadas e auditáveis, ligadas à observação LOS, ao produto e ao QA correspondentes.
- **Chaves e unicidade:** `id` (UUID PK); FK composta `fk_tech_interp_chain (los_observation_id, insar_product_id, quality_assessment_id)` → `los_observations(id, insar_product_id, quality_assessment_id) ON DELETE RESTRICT`; `UNIQUE (los_observation_id, interpretation_version)`.
- **Invariantes DB:** `interpretation_version >= 1`, `review_status IN ('DRAFT', 'UNDER_REVIEW', 'REVIEWED', 'SUPERSEDED')`, `conclusion_text`, `caveats_text` e `author_name` não vazios.

---

## 3. Decisões de Modelagem e Arquitetura

1. **Arquitetura Hexagonal Pura:** `com.ass.br.apiradar.evidence.domain` contém apenas tipos Java padrão, `shared` e JTS (`Point`/`Polygon`), sem dependências de Spring, JPA, Hibernate ou Servlet (verificado por `ArchitectureTest`).
2. **Semântica Estritamente Científica (Guardrail ArchUnit):** O módulo `evidence` proíbe por teste automatizado nomes de classes, campos e métodos ligados a `risk`/`risco`, deslocamento `vertical`, `cnn`, `alert` ou `haversine`.
3. **Integridade Referencial Forte (`ON DELETE RESTRICT` + FKs Compostas):** Nenhuma cena, burst, execução, produto, QA ou observação referenciada pode ser apagada, preservando rastreabilidade histórica e auditável.
4. **Compatibilidade Hibernate 6.5 / PostGIS / H2:** `checksum_sha256` usa `VARCHAR(64)` com validação regex em PostgreSQL e `JSONB` é mapeado via `@JdbcTypeCode(SqlTypes.JSON)` sem acoplamento textual de `columnDefinition`, mantendo `ddl-auto=validate` no PostGIS e `create-drop` no perfil de testes H2.

---

## 4. Limites Científicos desta Fase

- Toda medição persistida em `los_observations` é estritamente restrita ao componente `LOS` (`measurement_component = 'LOS'`).
- Não há conversão automática para deslocamento vertical ou decomposição 3D (que exigiria múltiplas geometrias orbitais ascendente/descendente e modelo documentado).
- Não há classificação automática de risco, emissão de alertas operacionais, inferência CNN/IA generativa, exposição de novos endpoints públicos nem habilitação de submissão HyP3 (`radar.processing.hyp3.execution-enabled=false` preservado).
