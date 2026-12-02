# Decisions

## D001 - Java 21 and Spring Boot 3.5.16

Use Java 21 and Spring Boot 3.5.16, a stable published release compatible with Java 21 and the working guide's JUnit 5 baseline. Its parent POM manages compatible library/plugin versions. Do not independently pin transitive dependencies without a demonstrated need.

Spring Initializr currently lists Boot 4.x releases rather than 3.5.x. The project is therefore authored as a minimal Maven project using the published 3.5.16 parent; no silent move to Boot 4 or its testing baseline is made. Revisit support and upgrades before deployment.

References: https://docs.spring.io/spring-boot/3.5/system-requirements.html and https://docs.spring.io/spring-boot/3.5/reference/testing/index.html

## D002 - Reproducible build with Maven Wrapper

Use official Maven Wrapper 3.3.4 only-script files and pin Maven 3.9.11. Both distributions were confirmed available from Maven Central. A global Maven installation is unnecessary. The first run downloads Maven and dependencies into the user's cache. No tools are installed globally.

Reference: https://maven.apache.org/tools/wrapper/

## D003 - Database-independent bootstrap

Task #01 includes only spring-boot-starter-web and spring-boot-starter-test. PostgreSQL, JPA, Flyway and Bean Validation are deferred to Task #02, after confirming the customer model. This avoids a datasource startup dependency and avoids temporary database credentials or an accidental in-memory database substitute.

## D004 - Feature-based single application

Use com.novashop.customerintelligence as the root package. Introduce customer/order/segmentation/report/recommendation packages when needed, with controller/service/repository/domain/DTO responsibilities. No premature interfaces, microservices or empty feature folders.

## D005 - Local HTTP startup verification

Default binding is 127.0.0.1:8080, configurable through SERVER_ADDRESS and SERVER_PORT. The startup test uses a random port and a real HTTP request. A root-path 404 is expected because no business endpoint is present. This is an unsecured local prototype, not a production deployment.

## D006 - Workspace and Git scope

The actual workspace is C:\Users\ASUS\Documents\ChatGPT\Java-Projects; the session initially referenced a nonexistent Java Projects directory. The parent has an existing Git repository and AGENTS.md. The application lives in customer-intelligence-api; its AGENTS.md is a copy of the shared guide so it remains available in a standalone repository.

Git status works outside the restricted runner; earlier work-tree/access errors were execution-environment limitations. Preserve the existing Git metadata and guide. The private GitHub repository is https://github.com/OnurEminBrtl/customer-intelligence-api. Task #01 does not commit, change remotes or push. Decide the standalone repository boundary before publishing so unrelated future projects are not included.

## D007 - Deterministic analytics before AI

Implement authoritative RFM, financial metrics and eligibility in Java/SQL. Agree on observation windows, currencies, refunds, thresholds and segment precedence before implementation. AI drafts/explanations are a later optional evaluation; no paid calls or external services are added in Task #01.

## D008 - Approved customer contract and persistence

The developer explicitly approved UUID identity, required stripped first/last names (1-100 characters), required normalized unique email (up to 254), and server-generated UTC audit timestamps. PUT replaces editable fields; missing records are 404, duplicates 409, invalid requests 400. Customer lists use bounded zero-based pagination and fixed createdAt/id ordering. Unknown fields are rejected. Customer updates currently use last-write-wins.

Use Spring Data JPA and Flyway with PostgreSQL; Hibernate ddl-auto=validate and open-in-view=false. A named case-insensitive unique email index is authoritative. saveAndFlush exposes concurrent constraint violations inside the transaction; only the relevant named violation becomes an email conflict. Static docs/openapi.yaml documents contracts without a new runtime dependency.

## D009 - Fresh PostgreSQL installation requested by the developer

Do not use the old internship-related PostgreSQL 15 installation, its service, saved connections or databases. Only --version/readiness checks were performed before this instruction; no old database login or data change occurred.

Install PostgreSQL 17.12 from the EDB Windows x64 binaries distribution 17.12-2 linked by postgresql.org. Check the publisher's SHA-256 file before extraction. Verified archive SHA-256: 520C8C6F19ABB3B31FA83EC5E486E2F769EEDD7593D94E60A7CDA8A5BFB4DF91.

Binaries are under ignored .tools/postgresql-17.12-2; data and generated credentials are under ignored .local. No system service registration, pgAdmin installation, system PATH change, external server or global PostgreSQL upgrade. The user explicitly requested this fresh installation. PostgreSQL is available under the PostgreSQL License; bundled binary dependencies retain their own licenses. Sources: https://www.postgresql.org/download/windows/ and https://www.enterprisedb.com/download-postgresql-binaries and https://www.postgresql.org/about/licence/.

Use SCRAM password authentication and loopback binding. The development database is customer_intelligence on port 55432. Each verification creates a separate novashop_test cluster on an available port and runs as a non-superuser application role. Successful test clusters are stopped and removed; failed clusters are stopped and retained for diagnostics. The scripts never fall back to a system PostgreSQL installation. PostgreSQL initialization can be slow on Windows; allow an explicit readiness timeout. Wait for pg_ctl itself rather than using Start-Process -Wait, which can wait for its long-running server descendants.

## D010 - Task #03 scope and approved order rules

The developer authorized continuing through Task #03 and stopping at the start of Task #04. Task #03 is the next vertical slice: order CRUD. The developer explicitly approved customer-linked UUID orders, positive amounts (12 integer digits plus 2 fractional digits), explicit PLN/EUR/TRY currencies, non-future orderedAt, PLACED -> COMPLETED/CANCELLED and COMPLETED -> REFUNDED transitions, immutable customer association, and blocking deletion of a customer with orders.

Use BigDecimal and NUMERIC(14,2); do not silently round money or convert/sum currencies. Creation always starts at PLACED. PUT supplies all editable fields. Purchase details can be edited while PLACED; after completion/cancellation/refund only an allowed status change or exact no-op is accepted. Repeated identical PUT is idempotent. No payment processing, line items or partial refunds. Order deletion is permanent for this synthetic learning MVP; revisit retention/audit requirements before real use.

Use a named database foreign key with ON DELETE RESTRICT and map its violation to customer deletion conflict. Order @Version optimistic locking prevents stale writes from overwriting a competing transition; concurrent update conflicts return 409. Lists use bounded pagination with orderedAt/id ordering and optional customerId filtering.

## D011 - Stop before RFM implementation

Task #04 will define deterministic RFM calculation. No RFM code or segment thresholds are implemented here. Before starting it, review observation window, reference date/time zone, eligible statuses, full refunds, deleted orders, currencies, no-order customers and scoring thresholds. Customer records are not marketing consent; no campaign sending is added.

## D012 - Shared test context and explicit local connection pool

The first combined test run passed all 43 unit/HTTP tests and 6 customer PostgreSQL tests but failed while creating a second Spring context: the second Hikari pool could not obtain Flyway's additional connection within 30 seconds. Windows PostgreSQL backend startup was observably slow; the failure was not treated as a pass.

Both integration classes now inherit one database configuration, allowing Spring to reuse the same context/pool. Tests and the explicit development profile use maximum pool size 4, minimum idle 2, 60-second acquisition timeout and 30-second validation timeout. This accommodates local process startup latency without skipping migration, constraints or tests. Production pooling remains a separate deployment decision.

Project PostgreSQL startup options suppress SQL statements and detailed row values in error logs (log_min_error_statement=panic, log_error_verbosity=terse). Application SQL exception messages are not logged, and API errors do not return rejected customer values. Retained diagnostics from earlier failed synthetic-only test runs may contain synthetic fixture values and remain ignored.

## D013 - Standalone repository and first publication

On 2026-11-30 the developer explicitly requested committing and pushing completed Tasks #02-03 with careful ignore/environment handling. The parent Java-Projects repository has no commits; preserve it and its guide. Initialize a separate Git repository at customer-intelligence-api so GitHub contains this project's files at its root and cannot inadvertently include sibling projects.

The first commit contains the required bootstrap foundation together with the completed customer/order vertical slices, tests and documentation. Do not reconstruct an artificial Task #02-only intermediate state. Target the existing private OnurEminBrtl/customer-intelligence-api repository on main, without force pushing.

Keep .tools, .local, target, actual .env files, generated connection/admin password files, private keys and database backups ignored. Commit .env.example with an empty password and document that it is not automatically loaded by Spring Boot. Preserve executable Git modes for Unix Maven Wrapper scripts. Inspect staged blobs for actual generated credentials before commit; no deployment or Task #04 implementation is included.

## D014 - Approved small Task #04 raw-RFM scope

The developer authorized Task #04 after the earlier stopping point and asked to avoid overengineering. They explicitly approved a single GET /api/v1/reports/rfm endpoint with required referenceDate/currency, default 365-day reference-inclusive UTC observation, current COMPLETED orders only, no currency mixing or refunded/deleted orders, and all current customers with null recency/zero frequency/monetary when no eligible purchases exist. orderedAt is used; no historical status reconstruction is claimed.

Implement raw metrics only. Defer 1-5 scoring thresholds and segment labels to a separately reviewed next task. Keep the existing controller/service/repository/DTO approach, PostgreSQL MAX/COUNT/SUM and BigDecimal, without new dependencies, infrastructure, jobs or schema changes. Bound lookbackDays to 1-3660 and page size to 1-100. Include explicit UTC interval metadata and only customer UUID/metrics, not names/emails. Null recency is not zero-day recency. Filters stay in the LEFT JOIN condition to preserve zero-purchase customers.

This supersedes D011's prior stopping instruction for Task #04 only. It does not authorize Task #05, deployment or an automatic commit/push of this new work. Full contract: docs/rfm.md.

## D015 - Task #04 publication

After reviewing the completed raw-RFM slice and its 79 passing tests, the developer explicitly requested committing and pushing Task #04. Publish the scoped source/test/documentation changes to the existing private repository's main branch without force push. Recheck staged blobs for generated credentials and excluded local data. This authorizes publication only; Task #05 and deployment remain out of scope.

## D016 - Approved rfm-v1 and Tasks #05-06

The developer explicitly approved the proposed thresholds, segment precedence and list/summary/export scope, then asked to proceed with proposed rules in other authorized stages without repeated routine confirmation. Treat those routine choices as authorized within the requested task scope; communicate meaningful scope changes. Do not automatically start Task #07 or publish/deploy this work based on that preference alone.

Implement the policy once in a native SQL CTE reused for list/count/summary/export, incorporating the existing raw RFM aggregation constant. Share its date validation through RfmWindow. No generic rule engine, new dependencies, migration, scoring table, snapshot scheduler or background export pipeline. Public policyVersion is rfm-v1; thresholds and precedence are documented in docs/segmentation.md and tested at their boundaries in PostgreSQL.

Use optional segment filtering before pagination; summary/export use the full selected population. Summary returns all five groups with zeros where absent. Export only typed identifiers/metrics/context, with no names/emails. Fetch at most 10001 rows, reject >10000 as 400 EXPORT_LIMIT_EXCEEDED before serialization, and allow exactly 10000. CSV is UTF-8 with quoted/doubled fields, CRLF, safe filename and no-store headers. Formula-start encoding is additional protection; typed output and exclusion of customer free text remain the primary defense.

## D017 - Tasks #07-08 recommendation baseline and safe demo

The developer explicitly requested completing Tasks #07-08. Use a small campaign-v1 switch mapping existing segment-summary groups to planning guidance, rationale, KPI and actual selected-population audience counts. Keep the existing date/currency/segment validation; no duplicate scoring rules or new repository. All five entries may appear with zero audience; a segment filter returns only that entry. Requires human review and never sends campaigns or invokes a model/provider.

Task #08 supplies a fixed synthetic SQL fixture (6 customers, 16 orders; referenceDate=2026-06-30), an explicit seed helper and a reproducible portfolio walkthrough. Seed only the new project-local development database after migrations. Use an atomic empty-table guard with locks; refuse repeat/non-empty loads rather than deleting or overwriting user data. Normal startup never seeds. Validate the same SQL file in disposable PostgreSQL tests and capture real local API sample outputs only from the synthetic demo.

Keep the completed scope backend-only. No frontend, production authentication/deployment, paid AI, campaign sender, new framework or automatic Git publication is included. Documentation must distinguish hypotheses/KPI names from measured campaign performance and preserve the developer learning review.

## D018 - Publish verified Tasks #05-08

The developer explicitly requested committing and pushing the completed work. Publish the coherent, verified segmentation/report/export/recommendation/demo slice to the existing repository's main branch without force push. Include only source, tests, documentation and synthetic demo fixtures/captured outputs. Keep real .env files, generated database credentials/data, local binaries and build artifacts excluded. Recheck staged blobs and the existing 165-test report before committing; no deployment or new feature work is included.

## D019 - First local MarketFlow web panel

On 2026-12-01 the developer requested proceeding with a modern website after reviewing available skills and design tools. Add a bounded, local, read-only React/TypeScript panel in web/ over the existing Java API: overview, customers, orders, segments, recommendations and CSV. Keep current business rules and project-local PostgreSQL; do not use the internship installation. Use Vite proxying, plain CSS, local fonts and Lucide, without new services/MCP connections or paid calls. No UI kit, state framework or charting dependency is needed for this slice. Deployment and Git publication are not included.

Keep report query drafts separate from applied values, abort obsolete requests, and distinguish full report charts from filtered/paged rows. Never invent growth trends or KPI results. Provide explicit loading/error/empty states and an opt-in labelled captured synthetic report, fixed to 2026-06-30/365 days/PLN. Demo mode disables live record navigation and CSV; it never seeds or mutates the database. Native dialog/focus behavior and reduced motion support are required. Desktop/mobile browser checks use existing Chrome through Playwright after the native helper failed to start (invalid-directory error 267). See docs/web.md and web/README.md.


## D020 - Close the portfolio scope and publish the local web panel

On 2026-12-01 the developer requested retaining this as the completed project, finalizing the README and pushing all appropriate work to GitHub, with attention to data exclusions. Treat the backend MVP and read-only local MarketFlow panel as the completed repository scope. Other industries or later roadmap modules are separate work, not requirements to implement now.

Commit the reviewed web source, tests, lockfile, scoped ignore rules and current documentation to the existing main branch without force push. Inspect the actual staged blobs for local credential values, token/private-key patterns and unwanted runtime files before committing. Include only clearly synthetic demonstration inputs/outputs; exclude PostgreSQL binaries/data, generated connection/password files, .env files, dependencies, build output, browser artifacts and logs. Verify the pushed remote head against the local commit and leave the working tree clean. This authorizes Git publication, not production deployment or a repository visibility change.

## D021 - Campaign stage in the existing MarketFlow repository

On 2026-12-02 the developer explicitly authorized Tasks #10–17 with no overengineering and no speculative features, after agreeing to extend the same repository/application. This supersedes D020's closure only for this new stage. Keep one feature-based Spring Boot application and the existing React panel; retain rfm-v1 and reuse SegmentationService for audience counts. No commit/push, deployment, provider connection, paid call, automated sender or next automation stage is authorized by this implementation request.

Use a small draft/active/completed/cancelled lifecycle, explicit version checks plus JPA optimistic locking, activation-count metadata and manually entered A/B aggregate results. Reuse CurrencyCode and Segment; BigDecimal remains authoritative. Dates are planning metadata; activation is manual and does not execute delivery. No deletion endpoint or recipient snapshot table is needed for this scope. Results are labelled MANUAL_UNVERIFIED; no causal lift, random assignment or statistical winner is claimed. Detailed contracts, formulas and limitations: docs/campaigns.md.

Secure all API data with Spring Security sessions, form login, BCrypt and default CSRF protection. ADMIN writes/reads, READER reads. Use environment-configured local accounts and ignored generated local credentials; no JWT/user-management service. Test old MVC validation separately from filters and cover real filters with dedicated security tests, authenticated PostgreSQL tests and browser login/logout scenarios. No security bypass is added to runtime.

## D022 - Publish verified campaign stage

On 2026-12-02 the developer explicitly requested committing and pushing the completed campaign stage to keep the existing GitHub repository current. Publish the verified Tasks #10–17 source, tests and documentation to the existing origin/main without force push. Include only synthetic demonstration inputs; exclude all generated credentials, database/runtime files, dependencies, build output and browser artifacts. Actual publication is represented by Git history and the remote branch. This authorizes publication of the existing work, not deployment or the Marketing Automation stage.
