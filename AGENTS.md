# AGENTS.md — Radar++ (`api-radar-deformacao`)

## Governança e Protocolo Obrigatório

Este repositório adota permanentemente o **PROTOCOLO-ANTIGRAVITY-001 v1.0**, que deve ser consultado e aplicado em todas as atividades futuras:

- [`docs/governanca/PROTOCOLO-ANTIGRAVITY-001.md`](docs/governanca/PROTOCOLO-ANTIGRAVITY-001.md)

## Seleção de Modelo e Orquestração

A seleção do modelo, o nível de raciocínio e a autorização para mecanismos adicionais de orquestração (como Swarm, Boost ou Teamwork) serão determinados exclusivamente pelo responsável humano, conforme recomendação do ChatGPT.

## Governança de Branches

- `dev`: branch oficial de integração do desenvolvimento.
- `releases`: branch destinada exclusivamente à consolidação de versões aprovadas.

## Governança de Branches

- `dev`: branch de integração do desenvolvimento.
- `releases`: branch destinada à consolidação de versões aprovadas.

## Documentos Arquiteturais e Operacionais Vigentes

Todas as decisões arquiteturais, operacionais e de segurança existentes permanecem preservadas, incluindo:

- Produto e regras de negócio: `docs/01-product/`
- Decisões arquiteturais (ADRs): `docs/05-architecture/adr/ADR-001-plataforma-persistencia.md`
- Arquitetura e homologações: `docs/architecture/cycle-04/`, `docs/architecture/cycle-05/`, `docs/architecture/cycle-06/`
- Domínio e linguagem ubíqua: `docs/domain/` e `docs/discovery/`
- Guardrails automatizados de arquitetura e isolamento semântico: `src/test/java/com/ass/br/apiradar/architecture/ArchitectureTest.java` e `LegacySemanticIsolationTest.java`
