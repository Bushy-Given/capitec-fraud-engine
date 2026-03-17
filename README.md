# Capitec Fraud Rule Engine

### Key Design Decisions

- **Strategy pattern** — each rule is a Spring bean implementing `FraudRule`. Adding a new rule requires only a new `@Component` class; the engine auto-discovers it via DI.
- **EvaluationContext** — recent transaction history is loaded once per evaluation cycle to avoid N+1 DB queries inside rules.
- **Risk scoring** — each rule contributes a weighted score; scores are capped at 100. A transaction is flagged when the total meets the configured threshold (default: 40).
- **Flyway migrations** — schema is version-controlled; `ddl-auto=validate` ensures the app won't start against a mismatched schema.
- **RFC 7807 Problem Details** — all error responses use Spring's `ProblemDetail` for a consistent, machine-readable format.

---

## Requirements

Java 25, Maven 3.9+, Docker 24+, Docker Compose v2+

---

## Quick Start (Docker Compose)

```bash
docker compose up --build
```

The API is available at http://localhost:8080

---

## Local Development (without Docker)

1. Start PostgreSQL

```bash
docker run -d \
  -e POSTGRES_DB=frauddb \
  -e POSTGRES_USER=frauduser \
  -e POSTGRES_PASSWORD=fraudpass \
  -p 5432:5432 \
  postgres:16-alpine
```

2. Run the application

```bash
./mvnw spring-boot:run
```

---

## Build

```bash
# Compile and package (skip tests)
./mvnw package -DskipTests

# Run unit tests only
./mvnw test

# Run all tests including integration tests
./mvnw verify
```

---

## API Documentation (Swagger UI)

Once the application is running, the interactive API docs are available at:

- Swagger UI (Docker Compose): http://localhost:8081/swagger-ui
- Swagger UI (local run): http://localhost:8080/swagger-ui
- Raw OpenAPI JSON spec: http://localhost:8081/api-docs

Swagger UI lets you explore all endpoints, view request/response schemas, and execute requests directly in the browser — no separate client needed.

---

## API Reference

### Submit a Transaction for Fraud Evaluation

```http
POST /api/v1/transactions
Content-Type: application/json

{
  "reference":       "TXN-2026-000001",
  "customerId":      "CUST-98765",
  "accountNumber":   "4055123456",
  "amount":          1500.00,
  "currency":        "ZAR",
  "merchantId":      "MERCH-001",
  "merchantName":    "Pick n Pay Greenpoint",
  "merchantCategory":"GROCERY",
  "transactionType": "DEBIT",
  "channel":         "POS",
  "countryCode":     "ZA",
  "timestamp":       "2026-03-17T14:30:00+02:00"
}
```

Response 201 Created:

```json
{
  "transaction": { "id": "...", "reference": "TXN-2026-000001", "status": "PROCESSED", ... },
  "riskScore":   0,
  "riskLevel":   "LOW",
  "flagged":     false,
  "alertId":     null,
  "triggeredRules": [],
  "reasons":     []
}
```

When flagged, `status` becomes `"FLAGGED"` and `alertId` is populated.

---

### Fraud Alerts

GET /api/v1/fraud-alerts — List all alerts (pageable, filterable by status and riskLevel)

GET /api/v1/fraud-alerts/statistics — Dashboard statistics

GET /api/v1/fraud-alerts/{id} — Get alert by ID

GET /api/v1/fraud-alerts/customer/{id} — Alerts for a customer

PATCH /api/v1/fraud-alerts/{id}/status — Update alert status

Update alert status:

```http
PATCH /api/v1/fraud-alerts/{id}/status
Content-Type: application/json

{
  "status":     "RESOLVED",
  "resolvedBy": "analyst@capitec.co.za",
  "notes":      "Confirmed legitimate — customer travel confirmed."
}
```

Alert statuses: OPEN → INVESTIGATING → RESOLVED or FALSE_POSITIVE

---

### Transactions

POST /api/v1/transactions — Submit transaction

GET /api/v1/transactions — List all (pageable)

GET /api/v1/transactions/{id} — Get by ID

GET /api/v1/transactions/by-reference/{ref} — Get by reference

GET /api/v1/transactions/customer/{id} — Customer history

GET /api/v1/transactions/{id}/fraud-analysis — Re-run fraud evaluation

### Rules

GET /api/v1/rules — List rules and enabled state

---

### Health & Metrics

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics
```

---

## Fraud Rules

VELOCITY_CHECK — score 40 — triggers when a customer makes more than 5 transactions within 10 minutes

LARGE_AMOUNT — score 35 — triggers when a single transaction exceeds R50,000

UNUSUAL_HOURS — score 20 — triggers when a transaction occurs between 23:00 and 05:00

DUPLICATE_TRANSACTION — score 50 — triggers when the same amount and merchant appear within 5 minutes

HIGH_RISK_MERCHANT — score 30 — triggers when the merchant category is GAMBLING, CRYPTOCURRENCY, WIRE_TRANSFER, or similar

RAPID_LOCATION_CHANGE — score 60 — triggers when a transaction occurs in a different country within 1 hour of the previous transaction

Alert threshold: a total score of 40 or more flags the transaction and creates a FraudAlert.

All thresholds are configurable via application.yml environment variables.

---

## Configuration

DB_URL — default: jdbc:postgresql://localhost:5432/frauddb — Database URL

DB_USERNAME — default: frauduser — DB username

DB_PASSWORD — default: fraudpass — DB password

PORT — default: 8080 — Server port

Rule thresholds can be overridden via `FRAUD_RULES_LARGE_AMOUNT_THRESHOLD`, etc. (Spring relaxed binding from env vars).

---

## Testing

```bash
# Unit tests (no DB required)
./mvnw test

# Integration tests (requires Docker for Testcontainers or H2 profile)
./mvnw verify -Pintegration
```

The integration tests use the `test` Spring profile with an in-memory H2 database — no external dependencies needed.

---

## Project Structure

```
src/
├── main/java/com/capitec/fraudengine/
│   ├── api/
│   │   ├── controller/          # REST controllers
│   │   └── dto/                 # Request / Response records
│   ├── config/                  # FraudRuleProperties (@ConfigurationProperties)
│   ├── domain/
│   │   ├── entity/              # JPA entities
│   │   └── enums/               # Domain enumerations
│   ├── engine/
│   │   ├── FraudRule.java       # Strategy interface
│   │   ├── FraudRuleEngine.java # Orchestrator
│   │   ├── EvaluationContext.java
│   │   ├── FraudEvaluation.java
│   │   ├── RuleResult.java
│   │   └── rules/               # 6 rule implementations
│   ├── exception/               # GlobalExceptionHandler + custom exceptions
│   ├── repository/              # Spring Data JPA repositories
│   └── service/                 # Business logic
└── main/resources/
    ├── application.yml
    ├── application-test.yml
    └── db/migration/V1__init_schema.sql
```
