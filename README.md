# MarketFlow — Customer Intelligence

A Java + marketing analytics portfolio project for **NovaShop**, a fictional e-commerce business. A Spring Boot API and a React web panel turn customer/order records into explainable RFM metrics, reviewed customer segments and deterministic campaign-planning suggestions.

**Status: complete for the agreed local portfolio scope.** Tasks #01-08 deliver the backend MVP; Task #09 delivers the read-only web panel. The project is retained at this scope. Customer/order editing is available through the API; the panel focuses on browsing, analysis and recommendations. There is no authentication, campaign sender, external AI integration or production deployment. Use synthetic data on localhost. Developer learning review remains separate.

## Business problem and delivered behavior

A marketing analyst needs to identify recent/repeat/high-value purchasers, inspect less-active audiences and choose a measurable retention hypothesis. The project provides:

- Customer/order CRUD with explicit validation, DTOs, PostgreSQL constraints and consistent problem responses.
- Order lifecycle rules, BigDecimal money, explicit PLN/EUR/TRY currencies and optimistic concurrency protection.
- Raw RFM over a specified UTC observation window and current eligible order states.
- Reviewed 1-5 scoring and one VIP, LOYAL, NEW, AT_RISK or INACTIVE segment per customer.
- Filtering before pagination, full-population segment summaries and safe bounded CSV exports.
- Segment-to-campaign guidance with actual audience counts, rationale, KPI names and human review; nothing is sent.
- A fixed synthetic demo with six customers and 16 orders, plus real PostgreSQL integration tests.
- A responsive web workspace with overview charts, customer/order pagination, segment exploration, recommendation details and CSV downloads.
- Explicit loading/error/empty states and an opt-in, clearly labelled fixed sample report when the API is unavailable.

These outputs support decisions; synthetic fixtures do not establish campaign uplift, churn prediction, consent or real commercial performance.

## Technology and architecture

**Backend:** Java 21, Spring Boot 3.5.16, Maven 3.9.11 via Wrapper 3.3.4, Spring MVC, Spring Data JPA, Bean Validation, PostgreSQL 17.12, Flyway, JUnit 5, Mockito and AssertJ. Spring Boot manages compatible dependency/plugin versions. OpenAPI is a checked-in contract, not a runtime Swagger service.

**Web:** React 19.3.1, TypeScript 7.0.2, Vite 8.4.0, plain CSS and Lucide. Manrope/Syne fonts are served locally. Vitest covers the API boundary; Playwright exercises the interface using the existing Chrome installation. The web build is separate from the Java JAR.

```mermaid
flowchart LR
    Client[Local MarketFlow panel or HTTP client] --> Controllers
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
web/           # React/TypeScript local analysis panel; separate npm build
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

## Open the web panel

With the Java API running, open another terminal from the repository root:

```powershell
cd web
npm ci
npm run dev
```

Use Node.js 24 (verified: 24.18.0) and npm. Open **http://127.0.0.1:5173**. Vite forwards /api requests to the local Java API on port 8080; no CORS changes or browser credentials are required.

The panel opens with **2026-06-30 / 365 days / PLN**, matching the documented synthetic fixture. It includes Overview, Customers, Orders, Segments and Recommendations. Apply date/window/currency together; segment filters affect the explorer before pagination. The charts summarize the full report. Recommendations name experiments and future KPIs, not measured marketing results.

If the API is unavailable, the user can explicitly choose **Explore sample report**. This visibly labelled snapshot has fixed parameters; live record browsing and CSV are disabled. It never seeds, replaces or resets database records.

Ctrl+C stops each local application server. Stop the project database with scripts/database.ps1 -Action Stop; data is preserved. See [web setup and architecture](web/README.md) and [design, acceptance and Turkish learning notes](docs/web.md).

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

The development profile uses a small 2-4 connection pool and explicit acquisition/validation timeouts for the observed Windows backend-startup latency. These are local settings, not production tuning. The normal Java application requires PostgreSQL. The API root at http://127.0.0.1:8080/ returns 404 because no root route exists; the web interface is served separately at port 5173.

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

Coverage includes CRUD, validation/errors, migration/constraints, money and UTC boundaries, score thresholds/precedence, filter-before-pagination, full-scope summaries, CSV injection/limit behavior, deterministic recommendations and atomic demo refusal. The isolated smoke test replaces persistence repositories; real database claims come from PostgreSQL tests. The full backend run on 2026-11-30 passed **97 unit/HTTP tests + 68 PostgreSQL integration tests = 165 tests**, with no failures/errors/skips. After the web work on 2026-12-01, the 97 database-independent Java tests passed again; the PostgreSQL integration suite was unchanged and was not rerun for that frontend-only slice. Actual execution details are recorded in [tasks](docs/tasks.md). Existing Java 21 Mockito dynamic-agent warnings are non-failing. CI is not configured.

For the web workspace:

```powershell
cd web
npm run build
npm test
npm run test:e2e
# Include the live scenario with the API and the documented seeded fixture running:
$env:WEB_LIVE_API = '1'
npm run test:e2e
Remove-Item Env:WEB_LIVE_API
```

Web verification on 2026-12-01: production build passed, **4 Vitest tests and 9 Chrome browser tests passed**, including the real Java API scenario. Desktop/mobile screenshots were visually inspected, including a corrected mobile metric overflow. The live scenario checks reports, currency changes, customer/order records, pagination and CSV. Without WEB_LIVE_API=1, that scenario is explicitly skipped. npm audit reported no vulnerabilities at verification time.

## Repository data and secrets

The repository contains application source, tests, dependency lockfiles, documentation, an empty-password .env.example and explicitly synthetic demo fixtures/captured report outputs. It contains no real customer dataset or generated database credentials.

Git excludes .env files, project-local PostgreSQL binaries and clusters (.tools/.local), connection/admin password files, database backups, Maven output (target), frontend dependencies (node_modules), web build output (dist), browser screenshots/reports/traces and local logs/IDE settings. These local files are not required in GitHub; documented commands reproduce dependencies and build artifacts.

## Limits and learning

This project is a localhost prototype with a read-only web panel, without authentication/authorization or production deployment. Review security, retention/auditing, consent, currency policy, scoring calibration and deployment settings before real use. There are no payments, partial refunds, status history, LLM calls or campaign execution. Offset pages/reports may change during concurrent edits.

Learning allocation is approximately 60% Java/software engineering and 40% marketing/business analytics. Explain the implementation, compare API outputs with the synthetic fixture and discuss the trade-offs using the [Turkish learning guide](docs/learning-guide.tr.md). Technical completion does not automatically complete the developer's learning review.

This repository is complete at the agreed local portfolio scope. Campaign Management System and Marketing Automation Platform remain separate possible future projects; they are not unfinished requirements of this project. An optional future AI experiment must compare against this deterministic baseline with explicit evaluation, privacy, cost, latency and failure behavior. See [requirements](docs/requirements.md) and [decisions](docs/decisions.md).
