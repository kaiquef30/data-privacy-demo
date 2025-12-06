
# Endpoint /api/query (POST)

Gera até 10 linhas sintéticas do dataset solicitado usando **amostras** do catálogo (`column_metadata.sample_value`)
e aplica **mascaramento** baseado em políticas ABAC.

## Request
```json
{
  "datasetUrn": "acme.analytics.customers",
  "filter": "ali" // opcional
}
```

Você também pode enviar o header opcional `X-Resource-Urn` para definir/forçar o URN do recurso.

## Response (200)
```json
[
  {"id":"1","email":"alice+1@example.com","phone":"+55 1199999-0001","name":"Alice"}
]
```

## Códigos de erro
- **404 Not Found**: dataset ainda não existe no catálogo (rode o discovery ou insira via seed).
- **401 Unauthorized**: faltou `-u user:password` no Basic Auth.

## Executar
```bash
# subir postgres e elastic (opcional)
docker compose -f src/main/resources/docker-compose.yml up -d

# rodar a app
./mvnw spring-boot:run
```

## Testes rápidos
```bash
curl -u user:password -H 'Content-Type: application/json' \ 
  -H 'X-User-Id: agent007' -H 'X-Purpose: support'   -H 'X-Legal-Basis: legitimate_interest' -H 'X-Consent-Granted: true'   -X POST http://localhost:8080/api/query   -d '{ "datasetUrn": "acme.analytics.customers", "filter": "ali" }'
```
