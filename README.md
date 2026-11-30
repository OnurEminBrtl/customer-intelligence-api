# Customer Intelligence API

A Java and marketing portfolio project for **NovaShop**, a fictional e-commerce business that wants to understand customers and improve retention through targeted campaigns.

**Current scope:** customer/order CRUD and a raw RFM report with PostgreSQL persistence, validation, pagination and problem responses (Tasks #02-04). See [tasks](docs/tasks.md) for actual verification and subsequent work. This is an unsecured localhost learning prototype, not a production deployment. Use synthetic data only.

## Learning goals and architecture

Approximately 60% Java/software engineering and 40% marketing/business analytics: connect reliable customer records to future STP, RFM and retention decisions. A customer record does not imply marketing consent. Synthetic metrics do not establish real campaign performance.

One Spring Boot application with feature-based packages: controller (HTTP/DTO) -> service (transactions/business rules) -> repository (JPA) -> PostgreSQL. Flyway owns the schema; Hibernate validates it. Entities are not exposed as API DTOs, open-in-view is disabled, and configuration comes from environment variables.

## Technology baseline

- Java 21 (verified with Temurin 21.0.12.1).
- Spring Boot 3.5.16; compatible JPA, validation, PostgreSQL JDBC and Flyway versions managed by its parent POM.
- Maven 3.9.11 via official Maven Wrapper 3.3.4; no global Maven required.
- JUnit 5/Jupiter, AssertJ and Mockito; PostgreSQL integration tests through Maven Failsafe.
- **New project-local PostgreSQL 17.12**, EDB Windows x64 distribution 17.12-2. It uses no old PostgreSQL installation or saved internship connection.
- A checked-in [OpenAPI contract](docs/openapi.yaml); no runtime Swagger endpoint or extra documentation dependency.

## Windows setup

Prerequisites: Windows x64, PowerShell, JDK 21 with `JAVA_HOME` and Java on `PATH`. First setup/build needs HTTPS access to Maven Central and EDB, and cache/disk write access. No Docker, system PostgreSQL service or administrative service installation is required.

Open PowerShell in the directory containing `pom.xml`:

```powershell
java -version
.\mvnw.cmd --version
# Run only on a fresh checkout; refuses to overwrite an existing local installation:
.\scripts\install-postgres.ps1
# Starts the new local database, sets credentials in the process, then starts Spring Boot with the development profile:
.\scripts\run.ps1
```

The current computer already has the separate project-local installation, so skip the installation command here. The install helper downloads the archive and the publisher's SHA-256 file from EDB over HTTPS and verifies integrity before extraction. It extracts server/client binaries, libraries and shared resources only; it does not install pgAdmin or modify system PATH/services.

The API binds to `127.0.0.1:8080`. Ctrl+C stops the application; the project development database remains available for subsequent runs. Manage it explicitly:

```powershell
.\scripts\database.ps1 -Action Status
.\scripts\database.ps1 -Action Stop
.\scripts\database.ps1 -Action Start
```

The development database uses port **55432**, database `customer_intelligence`, role `novashop_app` (not a superuser), and generated passwords. SCRAM authentication is required. Its data, local administrative credentials and connection metadata remain under ignored `.local/development/`. Do not share or commit those files. Stop the project database before moving its directory. If 55432 is occupied, resolve the conflict before initial setup; the helper does not stop other processes.

## Configuration and direct startup

| Variable | Default / requirement |
|---|---|
| `DB_URL` | Required JDBC PostgreSQL URL |
| `DB_USERNAME` | Required database role |
| `DB_PASSWORD` | Required password |
| `SERVER_ADDRESS` | `127.0.0.1` |
| `SERVER_PORT` | `8080` |

`scripts/run.ps1` supplies DB variables from ignored local connection metadata, then restores the previous process environment. For a separately provisioned database, set these variables yourself before `.\mvnw.cmd spring-boot:run` or `java -jar .\target\customer-intelligence-api-0.0.1-SNAPSHOT.jar`. On this Windows development machine, activate the development profile (`--spring.profiles.active=development` for the JAR); it uses a small 2-4 connection pool with 60-second acquisition and 30-second validation timeouts to accommodate observed slow local backend startup. These are local settings, not production tuning. The committed `.env.example` is a reference with an empty password, not a credential file. Spring Boot does not automatically read `.env` files. The normal application now requires PostgreSQL; the old database-free bootstrap behavior applies only to its isolated smoke test.

## Customer API

| Method | Path | Success |
|---|---|---|
| POST | `/api/v1/customers` | 201 with Location and response |
| GET | `/api/v1/customers/{id}` | 200 |
| GET | `/api/v1/customers?page=0&size=20` | 200 paginated response |
| PUT | `/api/v1/customers/{id}` | 200, full replacement of editable fields |
| DELETE | `/api/v1/customers/{id}` | 204; 409 if the customer has orders |

Required names are stripped and limited to 100 characters. Email is required, validated, stripped, lowercased with Locale.ROOT and limited to 254 characters. A case-insensitive unique database index is authoritative, including concurrent inserts. IDs are server-generated UUIDs; UTC audit timestamps have microsecond precision. Unknown input properties, including client-supplied ID/timestamps, are rejected.

Lists use zero-based pages, default size 20, maximum 100 and fixed ascending createdAt/id ordering. Offset pages can shift during concurrent writes. Updates currently use last-write-wins semantics. Missing records return 404; duplicates return 409; invalid input/JSON/UUID/pagination returns 400. Errors use application/problem+json and do not echo rejected customer values or SQL details. `/` still returns 404 because there is no root route.

PowerShell examples with synthetic data:

```powershell
$body = @{ firstName = 'Ada'; lastName = 'Lovelace'; email = 'ada@example.test' } | ConvertTo-Json
$customer = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8080/api/v1/customers' -ContentType 'application/json' -Body $body
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/customers/$($customer.id)"
Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/customers?page=0&size=20'
```

## Order API

POST/GET/list/PUT/DELETE use `/api/v1/orders` and `/api/v1/orders/{id}`, with the same success status conventions as customers. List supports `?customerId={uuid}&page=0&size=20`, bounded to 100, ordered by orderedAt/id. The customer association is immutable.

Creation requires customerId, totalAmount, currency and orderedAt; initial status is PLACED. Money uses BigDecimal/NUMERIC(14,2): positive, at most 12 integer and 2 fractional digits, no silent rounding. Supported currencies are explicit PLN/EUR/TRY; currencies are not converted or summed. orderedAt must not be in the future. PUT requires totalAmount/currency/orderedAt/status; omit customerId because it cannot change.

Allowed transitions: PLACED -> COMPLETED or CANCELLED; COMPLETED -> REFUNDED. Terminal states cannot be reopened, and exact no-op PUTs are allowed. Purchase details are editable while PLACED and frozen afterward. Invalid changes and stale optimistic-lock updates return 409. Deleting a customer with orders returns 409, enforced by a foreign key with no cascade. Order deletion is permanent for this synthetic learning MVP; revisit retention before real use. REFUNDED records a full-refund status without executing a payment. There are no line items, payment integration or partial refunds.

Example after creating `$customer` above:

```powershell
$orderBody = @{ customerId = $customer.id; totalAmount = 123.45; currency = 'PLN'; orderedAt = [DateTime]::UtcNow.ToString('o') } | ConvertTo-Json
$order = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8080/api/v1/orders' -ContentType 'application/json' -Body $orderBody
$update = @{ totalAmount = $order.totalAmount; currency = $order.currency; orderedAt = $order.orderedAt; status = 'COMPLETED' } | ConvertTo-Json
Invoke-RestMethod -Method Put -Uri "http://127.0.0.1:8080/api/v1/orders/$($order.id)" -ContentType 'application/json' -Body $update
```
## Raw RFM report

```powershell
Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/reports/rfm?referenceDate=2026-01-10&currency=PLN&lookbackDays=365&page=0&size=20'
```

referenceDate (today or earlier in UTC) and currency (PLN/EUR/TRY) are required. lookbackDays defaults to 365 and supports 1-3660, including the reference day. Page size defaults to 20, maximum 100. The response includes explicit UTC windowStart/windowEndExclusive boundaries and a page ordered by customer UUID.

For each current customer, the report computes raw recencyDays (UTC calendar days since the latest eligible orderedAt), frequency (eligible order count), and monetary (exact total in the selected currency). Only current COMPLETED orders in that window/currency count. PLACED/CANCELLED/REFUNDED and deleted orders are excluded. Customers without eligible purchases remain visible with null recency, zero frequency and 0.00 monetary. Customer names and emails are not included.

Example with **synthetic** data: eligible PLN purchases of 10.10 and 20.20, latest on referenceDate, produce R=0, F=2, M=30.30 PLN. An EUR purchase is separate. No currency conversion, 1-5 scores or VIP/other segment labels are applied.

This uses current records/statuses with an orderedAt observation window, not a historical as-of snapshot. Later refunds/deletions can change the same report. SQL performs the aggregation without loading every order into Java. No new dependency, schema migration, scheduler, cache or separately deployed service is introduced. Full definitions and limitations: [raw RFM contract](docs/rfm.md).
## Tests and build

```powershell
# Database-independent controller/service/smoke tests:
.\mvnw.cmd test
# Clean build and the same database-independent tests:
.\mvnw.cmd clean verify
# Full build plus real PostgreSQL migration and HTTP CRUD tests:
.\scripts\verify.ps1
```

The verification helper uses **only the new PostgreSQL 17.12 binaries**, creates a fresh password-protected test cluster on an available loopback port and a separate `novashop_test` database, runs `clean verify -Ppostgres-integration`, then stops that instance. On success it removes only its own generated cluster; on failure it retains ignored diagnostic files. Integration classes share the same test context/pool. It never resets the development database or touches the old PostgreSQL 15 service. A port allocation race fails visibly rather than targeting an unrelated database.

The integration profile requires TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD; use the helper to supply them safely. A plain `clean verify` does not run the `*IT` tests and does not prove PostgreSQL behavior. The smoke test explicitly replaces the repository and excludes database auto-configuration; only integration tests verify migration/persistence. The latest full result is recorded in tasks.md. Mockito currently emits a dynamic-agent warning on Java 21; actual test outcomes are recorded in tasks.md.

Maven output is under ignored `target/`. The Wrapper distribution includes optional mvnwDebug helpers. macOS/Linux can use `./mvnw` (after `chmod +x mvnw` if needed) for unit tests; the database helpers are Windows-specific, so a dedicated external PostgreSQL setup is required on those platforms.

## Scope and next decisions

See [requirements](docs/requirements.md), [customer contract](docs/customer-api-proposal.md), [decisions](docs/decisions.md) and [task results](docs/tasks.md). Task #04 implements only the explicitly approved raw-RFM contract. RFM scoring thresholds, mutually exclusive segments and recommendations remain future tasks requiring a separate rule review. RFM and financial rules will use deterministic Java/SQL. AI features, paid calls and automatic campaign sending are not implemented. No deployment has been performed; commit history is available in Git.
