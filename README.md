# Customer Intelligence API

A Java + marketing analytics portfolio backend for **NovaShop**, a fictional e-commerce business. It turns customer/order records into explainable RFM metrics, reviewed customer segments and deterministic campaign-planning suggestions.

**Scope:** the first MarketFlow backend MVP. There is no web UI, authentication, campaign sender, external AI integration or production deployment. Use synthetic data on localhost. Tasks #01-08 cover the API, tests and reproducible demo; developer learning review remains separate.

## Business problem and delivered behavior

A marketing analyst needs to identify recent/repeat/high-value purchasers, inspect less-active audiences and choose a measurable retention hypothesis. This API provides:

- Customer/order CRUD with explicit validation, DTOs, PostgreSQL constraints and consistent problem responses.
- Order lifecycle rules, BigDecimal money, explicit PLN/EUR/TRY currencies and optimistic concurrency protection.
- Raw RFM over a specified UTC observation window and current eligible order states.
- Reviewed 1-5 scoring and one VIP, LOYAL, NEW, AT_RISK or INACTIVE segment per customer.
- Filtering before pagination, full-population segment summaries and safe bounded CSV exports.
- Segment-to-campaign guidance with actual audience counts, rationale, KPI names and human review; nothing is sent.
- A fixed synthetic demo with six customers and 16 orders, plus real PostgreSQL integration tests.

These outputs support decisions; synthetic fixtures do not establish campaign uplift, churn prediction, consent or real commercial performance.

## Technology and architecture

Java 21, Spring Boot 3.5.16, Maven 3.9.11 via Wrapper 3.3.4, Spring MVC, Spring Data JPA, Bean Validation, PostgreSQL 17.12, Flyway, JUnit 5, Mockito and AssertJ. Spring Boot manages compatible dependency/plugin versions. OpenAPI is a checked-in contract, not a runtime Swagger service.

```mermaid
flowchart LR
    Client[HTTP client or future web panel] --> Controllers
    Controllers --> Services[Application services]
    Services --> Data[Spring Data JPA and SQL aggregation]
    Data --> PostgreSQL
    Services --> Policy[Deterministic campaign guidance]
```

One application with feature-based packages: customer, order, report, segmentation and recommendation. Controllers handle HTTP/DTOs; services enforce transaction/business boundaries; repositories handle persistence/aggregation. Flyway owns the schema, Hibernate validates it, and open-in-view is disabled. Reports aggregate in SQL without loading every order or issuing per-customer queries. There is no generic rule engine, cache, scheduler or microservice split.

```text
src/main/java/com/novashop/customerintelligence/
  customer/  order/  report/  segmentation/  recommendation/  common/
src/main/resources/
  application.yml  application-development.yml  db/migration/
src/test/java/com/novashop/customerintelligence/
scripts/       # project-local PostgreSQL lifecycle, run, verify and explicit demo seed
demo/          # synthetic SQL fixture and captured example outputs
docs/          # OpenAPI, business contracts, decisions, tasks and learning guide
```

## Quick start on Windows

Prerequisites: JDK 21 with JAVA_HOME/PATH configured, PowerShell, Windows x64, HTTPS access to Maven Central/EDB for initial downloads and write access to the Maven cache. No global Maven or Docker is needed.

From the directory containing pom.xml:

```powershell
java -version
.\mvnw.cmd --version
# Fresh checkout only; refuses to overwrite an existing local installation:
.\scripts\install-postgres.ps1
# Terminal 1: starts the project database and API with the development profile:
.\scripts\run.ps1
```

The separate PostgreSQL 17.12 installation is already present on the current development computer, so skip installation there. The installer helper verifies EDB's published SHA-256 checksum and extracts server/client resources under ignored .tools. It does not modify system PATH/services, install pgAdmin or use the old internship PostgreSQL installation.

The API binds to **127.0.0.1:8080**. The project database is **customer_intelligence on 55432**, using a generated-password, non-superuser role novashop_app. Data/connection metadata remain under ignored .local/development; no credentials are committed.

For the demo, after the application has applied migrations:

```powershell
# Terminal 2; only empty customer/order tables are accepted:
.\scripts\seed-demo.ps1
$context = 'referenceDate=2026-06-30&currency=PLN&lookbackDays=365'
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/reports/segments?$context"
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/recommendations?$context&segment=AT_RISK"
```

The seed transaction refuses non-empty/repeated loads and never truncates or resets existing records. Normal startup never seeds. Full walkthrough and expected synthetic results: [demo guide](docs/demo.md).

Ctrl+C stops the API; stop/preserve the project database explicitly:

```powershell
.\scripts\database.ps1 -Action Status
.\scripts\database.ps1 -Action Stop
.\scripts\database.ps1 -Action Start
```

## Configuration and packaged startup

| Variable | Requirement/default |
|---|---|
| DB_URL | Required PostgreSQL JDBC URL |
| DB_USERNAME | Required database role |
| DB_PASSWORD | Required password |
| SERVER_ADDRESS | 127.0.0.1 |
| SERVER_PORT | 8080 |

scripts/run.ps1 supplies DB variables from ignored connection metadata and restores the prior process environment afterward. .env.example has an empty password and is a reference only: Spring Boot does not automatically read .env files. For a separately provisioned database, set environment variables in the terminal/IDE.

After packaging, with DB variables configured:

```powershell
java -jar .\target\customer-intelligence-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=development
```

The development profile uses a small 2-4 connection pool and explicit acquisition/validation timeouts for the observed Windows backend-startup latency. These are local settings, not production tuning. The normal application requires PostgreSQL. `/` returns 404 because no root route exists.

## API overview

The full request/response contract is [docs/openapi.yaml](docs/openapi.yaml).

| Method | Path | Behavior |
|---|---|---|
| POST / GET | /api/v1/customers | Create (201/Location) / paginated list |
| GET / PUT / DELETE | /api/v1/customers/{id} | Read / replace editable fields / delete without orders |
| POST / GET | /api/v1/orders | Create PLACED order / paginated list, optional customerId |
| GET / PUT / DELETE | /api/v1/orders/{id} | Read / valid update or lifecycle transition / permanent demo deletion |
| GET | /api/v1/reports/rfm | Raw R/F/M page |
| GET | /api/v1/segments | Scored/segmented page, optional segment filter |
| GET | /api/v1/reports/segments | Full selected-population counts/totals |
| GET | /api/v1/reports/segments.csv | Complete selected CSV up to 10000 rows |
| GET | /api/v1/recommendations | At most five campaign-planning entries with audience counts |

Customers require stripped firstName/lastName (1-100 characters) and a valid email (up to 254), normalized with Locale.ROOT. A case-insensitive database unique index protects races. IDs and UTC microsecond audit timestamps are server controlled; unknown input fields are rejected.

Orders require customerId, positive totalAmount (12 integer + 2 fractional digits), explicit currency and non-future orderedAt. Creation starts PLACED; allowed transitions are PLACED -> COMPLETED/CANCELLED and COMPLETED -> REFUNDED. Customer association is immutable; purchase details are editable while PLACED and frozen afterward. Exact no-op PUTs are allowed. Optimistic locking protects order updates. Customers with orders cannot be deleted.

Missing records return 404; invalid input 400; email/state/foreign-key/concurrent-write conflicts 409. Errors use application/problem+json without SQL details or rejected customer values. Lists use zero-based page=0/size=20 (maximum 100), with fixed ordering. Customer updates currently use last-write-wins.

## Analytics rules and sample outputs

Reports/recommendations require referenceDate (today or earlier in UTC) and currency. lookbackDays defaults to 365 (1-3660), including the reference day. Only current COMPLETED orders in the selected currency/window count; refunds, cancelled/placed and deleted orders are excluded. No eligible purchase gives R=null, F=0, M=0.00 and null scores/INACTIVE. This is current-state analysis using orderedAt, not historical as-of status reconstruction.

Policies rfm-v1 and campaign-v1 are reviewed fictional-business assumptions. NEW is a recent single eligible purchase in the window, not proof of the first lifetime purchase. INACTIVE is not proof of churn. Summary/CSV cover the entire selected population; page/size apply to lists only. CSV has no names/emails, uses quoted UTF-8/CRLF with formula-start defense, and rejects >10000 rows explicitly rather than truncating.

For the fixed **synthetic** demo: six customers, 12 eligible PLN orders, **1435.00 PLN**, segment counts **1 VIP / 1 LOYAL / 1 NEW / 1 AT_RISK / 2 INACTIVE**. A separate eligible 500.00 EUR order is never mixed into PLN. At Risk guidance is WIN_BACK_EXPERIMENT with audienceSize=1, requiresHumanReview=true and automatedSendingEnabled=false.

Captured examples: [segment summary](demo/sample-summary.json), [recommendations](demo/sample-recommendations.json), [CSV](demo/sample-segments.csv). Definitions: [raw RFM](docs/rfm.md), [scoring/segments/export](docs/segmentation.md), [campaign policy and KPI interpretation](docs/recommendations.md).

## Verification

```powershell
# Fast controller/service/formatting tests; no database required:
.\mvnw.cmd test
# Clean package plus the same database-independent tests:
.\mvnw.cmd clean verify
# Full build plus real PostgreSQL integration tests:
.\scripts\verify.ps1
```

The full helper creates a fresh password-protected PostgreSQL 17.12 cluster on an available loopback port, runs clean verify -Ppostgres-integration, and stops/removes only its own successful test cluster. Failed test diagnostics remain ignored. Development data and old PostgreSQL installations are not reset. A plain Maven clean verify does not run the *IT integration suites.

Coverage includes CRUD, validation/errors, migration/constraints, money and UTC boundaries, score thresholds/precedence, filter-before-pagination, full-scope summaries, CSV injection/limit behavior, deterministic recommendations and atomic demo refusal. The isolated smoke test replaces persistence repositories; real database claims come from PostgreSQL tests. Final verified run: **97 unit/HTTP tests + 68 PostgreSQL integration tests = 165 passing tests**, with no failures/errors/skips. Actual execution details are recorded in [tasks](docs/tasks.md). Existing Java 21 Mockito dynamic-agent warnings are non-failing. CI is not configured.

## Limits and learning

This backend is a localhost prototype without authentication/authorization, production deployment or a frontend. Review security, retention/auditing, consent, currency policy, scoring calibration and deployment settings before real use. There are no payments, partial refunds, status history, LLM calls or campaign execution. Offset pages/reports may change during concurrent edits.

Learning allocation is approximately 60% Java/software engineering and 40% marketing/business analytics. Explain the implementation, compare API outputs with the synthetic fixture and discuss the trade-offs using the [Turkish learning guide](docs/learning-guide.tr.md). Technical completion does not automatically complete the developer's learning review.

Next roadmap projects are Campaign Management System and Marketing Automation Platform; a web panel is a separate future scope. An optional future AI experiment must compare against this deterministic baseline with explicit evaluation, privacy, cost, latency and failure behavior. See [requirements](docs/requirements.md) and [decisions](docs/decisions.md).
