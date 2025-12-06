# Data Privacy & Lineage Demo (kaiquef30)

Este projeto é um **microsserviço de privacidade e governança de dados** construído com Spring Boot 3 / Java 21. Ele atua como uma camada entre aplicações de negócio e as fontes de dados, centralizando catálogo, políticas de acesso e mascaramento de dados sensíveis. A ideia é mostrar, de forma prática, como implementar **privacy by design** em uma arquitetura moderna.

Na prática, ele permite que diferentes consumidores de dados (suporte, analytics, fraude, etc.) acessem o **mesmo dataset**, mas recebam respostas diferentes de acordo com a **base legal, propósito de uso, consentimento do titular e políticas definidas em DSL**. Campos sensíveis são automaticamente mascarados, hashados, tokenizados ou anulados via AOP, sem que o código de negócio precise conhecer a lógica de privacidade.

Além disso, o serviço constrói um **catálogo de metadados** a partir de fontes como PostgreSQL, S3 e Elasticsearch (via Spring Batch), registra **eventos de lineage** em OpenLineage/Marquez e mantém trilhas de auditoria de acesso a dados. Isso aproxima o projeto de cenários reais de LGPD/GDPR, data platforms internas e ambientes onde é necessário justificar “quem viu o quê, quando e por quê”.

Do ponto de vista de engenharia, o repositório serve como referência para: modelagem de catálogo, uso de ABAC (Attribute-Based Access Control) com DSL em YAML, integração com OpenLineage, descoberta de metadados em múltiplos sistemas, testes de integração com Testcontainers e boas práticas de exposição de APIs (DTOs na borda, segurança stateless, configuração externalizada).

> ⚠️ **Aviso importante**: este projeto é um **exemplo educacional**.  
> Não utilize em produção sem uma revisão de segurança, performance e conformidade feita pela sua equipe.

---

## Stack principal

- Java 21
- Spring Boot 3.5.x
  - spring-boot-starter-web
  - spring-boot-starter-security
  - spring-boot-starter-data-jpa
  - spring-boot-starter-batch
- PostgreSQL + Flyway
- Elasticsearch
- AWS S3 SDK (v2)
- Testcontainers (para testes de integração)
- springdoc-openapi (Swagger UI)

---

## Arquitetura (pacotes)

- `common`  
  Utilitários, anotações (`@Masked`, `@SensitiveField`), contexto de requisição, helpers de regex, sampling e criptografia.

- `catalog`  
  Entidades JPA (`Dataset`, `ColumnMetadata`, `LineageEdge`, `AccessLog`), repositórios e serviços de catálogo.

- `policy`  
  DSL de políticas (`masking-rules.yml`, `consent-rules.yml`), carregamento e engine ABAC.

- `masking`  
  Estratégias de mascaramento (hash, redact, nullify, tokenize) e o aspecto `MaskingAspect` que aplica as políticas
  em campos anotados com `@SensitiveField`.

- `batch`  
  Jobs de descoberta de metadados (JDBC, S3, Elasticsearch) usando Spring Batch.

- `lineage`  
  Construção e envio de eventos OpenLineage para um backend (ex.: Marquez).

- `api`  
  Controllers REST (`QueryController`, `CatalogController`, etc.), DTOs (`QueryRequest`, `QueryResponse`,
  `ColumnDTO`, `DatasetDTO`) e `QueryService`.

- `config`  
  Configuração de segurança (`SecurityConfig`), Jackson (`JacksonConfig`) e OpenAPI (`OpenApiConfig`).

---

## Configuração

Todas as credenciais sensíveis são externalizáveis via **variáveis de ambiente**, com defaults amigáveis para desenvolvimento.

Principais propriedades (ver `src/main/resources/application.yml`):

```yaml
spring:
  security:
    user:
      name: ${SPRING_SECURITY_USER_NAME:user}
      password: ${SPRING_SECURITY_USER_PASSWORD:password}

  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5433/dpl}
    username: ${SPRING_DATASOURCE_USERNAME:dpl}
    password: ${SPRING_DATASOURCE_PASSWORD:dpl}
```

Tokenização / hashing:

```yaml
masking:
  tokenization:
    secret: ${MASKING_TOKENIZATION_SECRET:change-me-super-secret}
    salt: ${MASKING_TOKENIZATION_SALT:change-me-salt}
```

Conectores de descoberta:

```yaml
connectors:
  jdbc:
    url: ${CONNECTORS_JDBC_URL:jdbc:postgresql://localhost:5433/dpl}
    username: ${CONNECTORS_JDBC_USERNAME:dpl}
    password: ${CONNECTORS_JDBC_PASSWORD:dpl}
    schemas: ["public"]
  s3:
    enabled: ${DISCOVERY_S3_ENABLED:false}
    bucket: ${DISCOVERY_S3_BUCKET:my-sensitive-bucket}
    prefix: ${DISCOVERY_S3_PREFIX:raw/}
    region: ${DISCOVERY_S3_REGION:us-east-1}
  elastic:
    enabled: ${DISCOVERY_ELASTIC_ENABLED:true}
    host: ${DISCOVERY_ELASTIC_HOST:http://localhost:9200}
    indexPatterns: ["${DISCOVERY_ELASTIC_INDEX_PATTERN:customers-*}"]
```

---

## Como rodar

1. Suba Postgres e Elasticsearch (opcional) com Docker Compose:

```bash
docker compose -f src/main/resources/docker-compose.yml up -d
```

2. Rode a aplicação:

```bash
./mvnw spring-boot:run
# ou
./mvnw clean package && java -jar target/kaiquef30-*.jar
```

A aplicação sobe na porta **8080** por padrão.

---

## Segurança & contexto de privacidade

- Autenticação HTTP Basic, configurável via `SPRING_SECURITY_USER_NAME` e `SPRING_SECURITY_USER_PASSWORD`.
- `SecurityConfig` define:
  - Endpoints públicos: `/actuator/**`, `/v3/api-docs/**`, `/swagger-ui.html`, `/swagger-ui/**`
  - Demais endpoints requerem autenticação
  - Sessão **STATELESS** (`SessionCreationPolicy.STATELESS`)

O filtro `privacyRequestContextFilter` lê os headers abaixo e popula um `RequestContext` usado pelo motor de políticas:

- `X-User-Id`
- `X-Purpose`
- `X-Legal-Basis`
- `X-Consent-Granted`
- `X-Resource-Urn` (opcional, para definir URN do recurso)

---

## Endpoints principais

### Catálogo

- `GET /api/catalog/datasets`  
  Retorna uma lista de `DatasetDTO` com os datasets conhecidos pelo catálogo.

- `GET /api/catalog/datasets/{namespace}/{name}/columns`  
  Retorna metadados das colunas (`ColumnDTO`).

### Query sintética + mascaramento

- `POST /api/query`  
  Gera até 10 linhas **sintéticas** de um dataset (usando `column_metadata.sample_value` como base)
  e aplica mascaramento baseado nas políticas ABAC e nos headers de contexto.

Documentação detalhada desse endpoint: veja [`README_QUERY_ENDPOINT.md`](README_QUERY_ENDPOINT.md).

### Discovery & lineage

- Endpoints para disparar discovery (JDBC, S3, ES) e envio de lineage, seguindo as configurações
  em `application.yml` e nas entidades do pacote `batch` / `lineage`.

---

## Swagger / OpenAPI

Com a aplicação rodando:

- UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

---

## Testes

O projeto inclui:

- Testes de integração com Postgres e Elasticsearch via **Testcontainers**
- Testes de segurança web
- Testes unitários do motor de políticas

Execute:

```bash
./mvnw test
```

---

## Boas práticas aplicadas

Algumas melhorias já aplicadas neste repositório:

- **DTOs na borda** da API (`DatasetDTO`, `ColumnDTO`), evitando expor diretamente entidades JPA.
- **Config sensível externalizada** via variáveis de ambiente (`datasource`, usuário de segurança, secrets de tokenização, conectores).
- **Sessão HTTP stateless** em `SecurityConfig`.
- Utilização explícita de `StandardCharsets.UTF_8` em utilitários criptográficos.
- `.gitignore` configurado para ignorar diretórios de build (`target`) e metadados de IDE (`.idea`).

Sinta‑se à vontade para abrir issues ou PRs com sugestões adicionais.

---

## Licença

Este projeto está disponível sob a licença **MIT**.  
Veja o arquivo [`LICENSE`](LICENSE) para mais detalhes.
