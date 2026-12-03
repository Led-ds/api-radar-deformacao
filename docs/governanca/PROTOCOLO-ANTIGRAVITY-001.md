# PROTOCOLO-ANTIGRAVITY-001
## Engenharia de software orientada à qualidade e eficiência de consumo

**Versão:** 1.0

**Data:** 02/12/2026

**Aplicabilidade:** Atraca+, Radar++ e MEI em Dia.

### 1. Objetivo

Maximizar a qualidade das entregas, reduzindo consumo desnecessário de tokens, créditos, tempo de processamento e retrabalho.

### 2. Princípios obrigatórios

- Preservar arquitetura, DDD, SOLID, Clean Code e segurança.
- Respeitar os critérios de aceite e a Definition of Done.
- Não reduzir cobertura de testes para economizar créditos.
- Não enfraquecer assertions para obter testes aprovados.
- Não ampliar o escopo autorizado.
- Não repetir planejamento arquitetural previamente aprovado.

### 3. Contexto e investigação

- Consultar inicialmente os arquivos diretamente relacionados à atividade.
- Expandir a investigação somente quando houver dependência ou impedimento identificado.
- Evitar releitura integral de documentos já consolidados na especificação.
- Não realizar auditorias gerais do repositório sem solicitação.
- Informar divergências entre especificação e implementação existente.

### 4. Implementação

- Trabalhar em uma atividade por vez.
- Preservar alterações locais não relacionadas.
- Reutilizar padrões, componentes e abstrações existentes.
- Não introduzir dependências desnecessárias.
- Não realizar refatorações oportunistas.
- Não modificar contratos públicos fora do escopo.

### 5. Testes

- Executar testes direcionados durante a implementação.
- Diagnosticar a causa das falhas antes de repetir comandos.
- Executar a regressão exigida pela Definition of Done.
- Não repetir suítes completas quando uma verificação direcionada for suficiente.
- Preservar a CI completa como etapa obrigatória antes do merge.

### 6. Delegação de agentes

- Priorizar execução individual para tarefas simples.
- Utilizar Orchestrator quando houver benefício na separação entre planejamento e execução.
- Não iniciar Swarm, Boost ou Teamwork sem autorização específica.
- Quando autorizado, limitar agentes ao menor conjunto necessário.
- Evitar sobreposição de responsabilidades e edição concorrente dos mesmos arquivos.

### 7. Segurança operacional

- Não expor credenciais, tokens ou secrets.
- Não alterar infraestrutura cloud sem autorização.
- Não realizar deploy, commit, push ou merge sem a autorização exigida pela governança.
- Não executar operações destrutivas fora do escopo.

### 8. Comunicação

Apresentar relatórios objetivos contendo:

- Alterações realizadas.
- Evidências dos critérios de aceite.
- Testes executados e resultados.
- Impedimentos e riscos.
- Pendências de aprovação.
- Consumo da atividade, quando essa informação estiver disponível.

Não produzir relatórios intermediários extensos ou repetir informações já apresentadas.

### 9. Impedimentos

Quando uma atividade exigir mudança arquitetural, ampliação de escopo ou consumo significativamente superior ao esperado, interromper o ponto afetado e solicitar orientação.

**Qualidade é obrigatória. Desperdício não.**
