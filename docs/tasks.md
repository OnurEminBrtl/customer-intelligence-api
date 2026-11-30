# Tasks

## Current task

Tasks #01-03 are technically implemented and published in commit 132d533. The developer subsequently authorized Task #04 and explicitly approved a small raw-RFM slice. Task #04 is technically implemented and verified; scoring/segments and future tasks remain out of scope. Developer learning review remains a discussion rather than an automatically completed checkbox.

## Task #01 - Bootstrap

Engineering status: complete. Java 21, Spring Boot 3.5.16, Maven Wrapper 3.3.4 and Maven 3.9.11; initial web/test foundation and English documentation.

Historical verification: the original single startup test, clean verify, and packaged JAR startup all passed on 2026-11-30. Later tasks correctly changed normal startup to require PostgreSQL. The current isolated smoke test replaces repositories and excludes persistence auto-configuration; it does not prove real database behavior.

The shared working guide is unchanged; project AGENTS.md matches the parent guide's SHA-256.

## Task #02 - Customer API

Engineering status: implemented and verified. Learning review: pending discussion.

- [x] Customer model and contract explicitly confirmed by the developer.
- [x] Entity, request/response/page DTOs, repository, transactional service and REST controller.
- [x] Required names/email, normalization with Locale.ROOT, bounded pagination and explicit errors.
- [x] Flyway V1 schema, authoritative case-insensitive email uniqueness and Hibernate validation.
- [x] Unknown client-controlled ID/audit fields rejected; timestamps use UTC/microseconds.
- [x] New, separate PostgreSQL installation requested by the developer; no use of the old internship databases.
- [x] Documentation and OpenAPI contract.
- [x] Actual customer CRUD/constraint tests on PostgreSQL 17.12.

Initial Task #02 validation: 21 unit/HTTP tests plus 6 PostgreSQL integration tests passed with BUILD SUCCESS. Those customer tests were also rerun successfully as part of the final Task #03 verification.

Task #03 extends deletion behavior: a customer with orders is protected by a named foreign key and returns 409; no cascade deletion.

## Task #03 - Order API

Engineering status: implemented; final verification passed. Learning review: pending discussion.

- [x] Order rules explicitly confirmed by the developer.
- [x] Customer-linked UUID order CRUD with request/response/page DTOs.
- [x] BigDecimal/NUMERIC(14,2), positive amounts, explicit PLN/EUR/TRY and non-future orderedAt.
- [x] PLACED -> COMPLETED/CANCELLED and COMPLETED -> REFUNDED; terminal-state protection and idempotent no-ops.
- [x] Purchase details editable while PLACED, immutable customer association and frozen details afterward.
- [x] Flyway V2, foreign-key customer deletion guard, pagination and optional customerId filtering.
- [x] Optimistic locking prevents stale status overwrites; corresponding 409 response.
- [x] Unit/HTTP tests and actual PostgreSQL lifecycle/constraint tests.
- [x] Requirements, decisions, README and OpenAPI updated.

No payment processing, line items, partial refunds, campaign sending, RFM or segmentation is included.

## Historical verification for Tasks #01-03 - 2026-11-30 (Europe/Istanbul)

Environment: Windows x64, Temurin Java 21.0.12.1, Maven 3.9.11, newly installed project-local PostgreSQL 17.12 (EDB 17.12-2).

| Check | Result |
|---|---|
| PostgreSQL archive integrity | SHA-256 matches the publisher's checksum |
| New postgres/initdb/psql binaries | Report PostgreSQL 17.12 |
| `.\mvnw.cmd -B -ntp test` after Task #03 | BUILD SUCCESS; 43 tests, 0 failures/errors/skips |
| Final `.\scripts\verify.ps1` | `clean verify -Ppostgres-integration`: BUILD SUCCESS |
| Final unit/HTTP/smoke tests | 43 tests, 0 failures/errors/skips |
| Final customer PostgreSQL integration tests | 6 tests, 0 failures/errors/skips |
| Final order PostgreSQL integration tests | 6 tests, 0 failures/errors/skips |
| Total final tests | 55 passed; no skipped tests |
| Flyway migrations | V1 and V2 applied on a fresh PostgreSQL database |
| Database constraint behavior | Case-insensitive email uniqueness and order/customer foreign key verified |
| Stale order update | Rejected by optimistic locking; newer status retained |
| OpenAPI file | Parsed with existing SnakeYAML; duplicate keys rejected; all local refs resolved |
| PowerShell scripts | Parser checks passed |
| Source whitespace | Checks passed |
| Generated database credentials | Absent from source/docs/scripts; only ignored local storage |
| Private-key/API-token scan | No patterns found in Git candidate files |
| Git ignores | .tools, .local, target and .env excluded |

The final verification cluster is disposable and is stopped/removed on success. Earlier failed synthetic-only clusters are stopped and retained under ignored .local for diagnosis. No development database is reset by tests.

### Failures investigated rather than hidden

The first Windows pg_ctl startup attempt timed out and the initial Start-Process -Wait waited on server descendants. The helper now waits for pg_ctl itself with an explicit readiness allowance.

The first combined integration run passed the customer suite but failed on the second context's connection acquisition timeout. Both integration classes now share one context; test/development pooling is configured explicitly for slow Windows backend startup. The complete final rerun passed. No migration or business test was skipped to obtain that result.

Mockito still reports dynamic Java-agent loading warnings on Java 21. They did not fail the build. Production security, deployment pool sizing, real audit/retention rules and customer optimistic concurrency are not part of these tasks; customer edits currently use last-write-wins.

The developer explicitly authorized committing and pushing Tasks #02-03 after the completed implementation. Publication uses a standalone Git repository rooted at customer-intelligence-api, including its required bootstrap foundation; the existing parent repository and guide are preserved. No deployment is included. Before commit, inspect staged contents and verify that local PostgreSQL binaries/data, credentials, .env files and build output are excluded. Actual publication is represented by Git history and the remote branch.

## Task #04 - Raw RFM (implemented and verified)

The developer approved one read-only endpoint with required referenceDate/currency, default 365-day inclusive UTC window, current COMPLETED orders, per-currency totals and null/zero metrics for no eligible purchases. See docs/rfm.md for the complete contract. Code and focused tests are complete; clean verify passed with actual PostgreSQL integration tests. No scoring thresholds, segments, new framework or schema migration are introduced.

## Developer learning review for the discussion

1. Why have both API validation and database constraints? What race does saveAndFlush expose?
2. Why use BigDecimal plus explicit currency, and why is a PLACED order different from a completed purchase for RFM?
3. How do Flyway migration, entity/DTO separation, transactions and optimistic locking protect different aspects of the system?

Marketing connection: customer and order records now support future segmentation inputs. They do not yet produce RFM scores, retention claims, marketing permission or campaign outcomes.

## Final packaged application check

The generated JAR was started with the development profile and the newly provisioned customer_intelligence database on port 55432. Both `/api/v1/customers` and `/api/v1/orders` returned HTTP 200 with zero totalElements, confirming a fresh development database. Flyway V1 and V2 were present and successful. The application database role novashop_app reported rolsuper=false. PostgreSQL log settings reported log_min_error_statement=panic and log_error_verbosity=terse.

The packaged application and project development PostgreSQL instance were stopped after verification; development data and generated credentials are preserved under ignored .local/development. The next run can use scripts/run.ps1. No test or application process is intentionally left running. No global PostgreSQL service or old internship database was changed.

For Task #04 discussion, also decide whether orderedAt is the relevant business event date: this MVP does not record a completedAt timestamp or historical status transitions, so it cannot reconstruct historical as-of status without additional modeling.

## Task #04 verification - 2026-11-30 (Europe/Istanbul)

- [x] Raw-RFM scope explicitly approved; business rules documented in docs/rfm.md.
- [x] One read-only endpoint, SQL aggregation, DTOs and existing pagination/error conventions.
- [x] UTC inclusive-date/half-open-timestamp window, current COMPLETED status, selected currency only.
- [x] Null recency and zero frequency/monetary for customers without eligible purchases.
- [x] Unit/HTTP validation and actual PostgreSQL edge cases verified.
- [x] README, requirements, decisions and OpenAPI updated.
- [x] No dependencies, infrastructure, schema migration, scoring or segment rules added.
- [ ] Developer learning review (not marked complete on the developer's behalf).

| Executed check | Result |
|---|---|
| Initial full unit run | 60 tests, 1 fixture-related failure: Mockito returned default Integer 0 instead of intended null |
| Targeted RfmServiceTest after explicit null fixture correction | BUILD SUCCESS; 9 tests passed |
| Final scripts/verify.ps1 | clean verify -Ppostgres-integration: BUILD SUCCESS |
| Final unit/HTTP/smoke tests | 60 passed; 0 failures/errors/skips |
| Existing customer/order PostgreSQL tests | 12 passed; 0 failures/errors/skips |
| New RFM PostgreSQL tests | 7 passed; 0 failures/errors/skips |
| Final total | 79 passed; no skipped tests |
| Disposable test cluster | Stopped and removed on success; development database unchanged |
| OpenAPI document | Parsed; no duplicate keys; all local references resolve |

The Mockito fixture was corrected to represent the approved no-purchase case accurately; the expected null contract was not weakened. Actual PostgreSQL tests also verify null recency. Existing Java 21 Mockito dynamic-agent warnings remain non-failing and unchanged.

The new seven production files live under report/{controller,service,repository,dto}. Existing error handling gains only the RFM 400 case, and the database-free smoke test replaces the additional read-only repository. No all-order entity loading, per-customer queries, stored snapshots, scheduler, cache, generic analytics framework or new external service is introduced.

Task #04 uses current records/statuses, not historical as-of status. Same parameters can yield different results after later order edits/deletions; UTC calendar recency is window-relative, not lifetime recency. No names/emails are returned. The local API remains unsecured and is not production-ready.

After verification, the developer explicitly authorized committing and pushing Task #04 to the existing private repository. Publication is recorded in Git history and the remote main branch. Task #05 is not started. Suggested next scope: separately review 1-5 scoring thresholds, mutually exclusive segment rules, precedence and no-purchase handling before implementing scores/segments.

Learning questions: Why is null recency different from zero? Why do eligibility filters belong in the LEFT JOIN condition when every customer must remain visible? Why must monetary values be kept in separate currencies?
