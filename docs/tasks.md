# Tasks

## Current status

As of 2026-12-02, the developer has authorized and the repository now includes the campaign stage (#10–17) in this same application/repository. Its acceptance and dated verification are recorded below. The earlier first-stage closure remains historical; see D021 and docs/campaigns.md. The developer subsequently authorized committing/pushing this stage; actual publication is represented by Git history and origin/main. No deployment is included. Developer learning review is still pending discussion.

Tasks #01-08 of the first backend MVP are technically implemented and verified. The final complete run has 165 passing tests, and the packaged application was also exercised with the local synthetic demo. Developer learning review remains a discussion, not an automatically completed checkbox. The developer has now explicitly authorized publication of Tasks #05-08; actual publication is represented by Git history and the remote main branch. The backend Tasks #01-08 added no frontend, production deployment, campaign sender or paid AI integration. The separately authorized local web panel is recorded under Task #09 below.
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

## Tasks #05-06 - Preparation history

The developer authorized Tasks #05 and #06. A concrete proposed scoring/segment/filter/summary/export contract is in docs/segmentation.md and has been presented for review, as required by AGENTS.md. Thresholds and precedence were initially held pending confirmation; the developer subsequently approved them and authorized continuation.

Independent preparation: CsvCell encoder and its 13 passing tests; shared RfmWindow extraction with all 9 existing service tests passing; existing raw aggregation SQL exposed for reuse. The implementation and verification that followed approval are recorded below. No new dependencies, schema changes or Task #07 work were introduced.

## Tasks #05-06 - Implemented and verified (2026-11-30, Europe/Istanbul)

The developer explicitly approved the proposed rfm-v1 thresholds, precedence and export rules. They also requested proceeding with proposed routine rules in other authorized stages without repeatedly asking. This does not mark learning review complete or start unrelated tasks.

### Task #05 - RFM scoring and mutually exclusive segments

- [x] Fixed reviewed 1-5 R/F/M scores for all three supported currencies.
- [x] VIP/LOYAL/NEW/AT_RISK/INACTIVE precedence, exhaustive coverage and null no-purchase scores.
- [x] Existing raw eligibility SQL and UTC date validation shared without changing raw-RFM behavior.
- [x] Scores/segments computed on demand; no migration, snapshot store, cache or rule-engine dependency.
- [x] Actual PostgreSQL threshold boundaries and segment precedence tested.

### Task #06 - Filtering, summaries and safe bounded CSV

- [x] Optional segment filtering before pagination/counting; stable UUID ordering.
- [x] Full-population summary: customer/order counts and monetary totals in one requested currency.
- [x] Five summary groups with zeros for absent groups; no page-sized totals.
- [x] UTF-8/CRLF CSV, quoted/doubled fields, formula-start defense, safe attachment/no-store headers.
- [x] No names/emails in the output; null scores remain empty rather than misleading zeros.
- [x] Empty CSV, exact 10000-row success and explicit 10001-row failure with no truncation verified.
- [x] README, policy contract, requirements, decisions and OpenAPI updated.

| Executed check | Actual result |
|---|---|
| Focused CsvCellTest | 13 tests passed |
| RfmServiceTest after shared window extraction | 9 tests passed |
| Full default Maven test before integration | BUILD SUCCESS; 84 tests passed |
| Final scripts/verify.ps1 | clean verify -Ppostgres-integration: BUILD SUCCESS |
| Final unit/HTTP/smoke tests | 84 passed; no failures/errors/skips |
| Existing customer/order/raw-RFM PostgreSQL tests | 19 passed |
| Segmentation/report/export PostgreSQL tests | 46 passed |
| Final total | 149 passed; no skipped tests |
| OpenAPI | Eight path templates parsed; no duplicate keys; all local references resolved |
| Test cluster | Stopped/removed on success; development data and old PostgreSQL untouched |

Real integration tests verified boundary values on each currency, recency/frequency edges, inactive/no-order nulls, high-value At Risk/Inactive precedence, filtering before pagination, full-population summary balance, full filtered CSV independent of list page, exclusion of refunded/other-currency/out-of-window orders, and the exact export cap. Synthetic customer names deliberately included formula starts; they were absent from CSV.

Final scope remains local prototype behavior. The policy thresholds are reviewed learning assumptions, not calibrated predictions or exchange rates. NEW is a recent single eligible purchase in this window, not a proven first lifetime purchase; INACTIVE is not proof of churn. Reports reflect current records/statuses and can change after edits/deletions. CSV formula escaping is defense in depth for typed output, not a universal guarantee for arbitrary later spreadsheet edits. The existing Java 21 Mockito agent warning remains non-failing.

At the end of Tasks #05-06, no commit/push/deployment or Task #07 work had been performed. The proposed next task at that point was deterministic segment-to-campaign recommendations; no automatic campaign sending. Developer learning review is pending discussion: Why filter before pagination? Why do a page, a full summary and a complete CSV have different scopes? Why does policy precedence matter even when the raw RFM scores are correct?

## Tasks #07-08 - Implemented and verified (2026-11-30, Europe/Istanbul)

The developer explicitly requested completing both tasks. Scope stayed with the first backend MVP; no frontend, deployment, paid service or automatic campaign sending was introduced.

### Task #07 - Deterministic campaign recommendations

- [x] GET /api/v1/recommendations reuses the full selected-population segment summary.
- [x] campaign-v1 maps all five segments to objective/action/KPI/rationale and actual audience counts.
- [x] Optional segment filter, zero audiences and existing date/currency/window validation preserved.
- [x] Both policy versions exposed; human review required; automated sending disabled.
- [x] Determinism, complete mapping, invalid input and actual PostgreSQL audience behavior verified.

### Task #08 - Synthetic demo, scenarios and portfolio documentation

- [x] Six synthetic customers and 16 fixed orders, with a 2026-06-30 reference date.
- [x] Explicit SQL seed and PowerShell helper; atomic empty-table guard; no reset/truncate/delete path.
- [x] Real PostgreSQL tests prove repeat/non-empty refusal preserves existing records.
- [x] Demo exercises all segments, excluded statuses, separate currencies, recommendations and CSV.
- [x] Portfolio README includes problem, architecture, setup, API, sample outputs, tests and limitations.
- [x] Recommendation/KPI contract, reproducible walkthrough and Turkish learning guide included.
- [x] Actual packaged application responses captured as demo/sample-summary.json, sample-recommendations.json and sample-segments.csv.
- [ ] Developer learning review (requires the developer's explanation/discussion).

| Executed check | Actual result |
|---|---|
| Full default Maven test | BUILD SUCCESS; 97 tests passed |
| Final scripts/verify.ps1 | clean verify -Ppostgres-integration: BUILD SUCCESS |
| Final unit/HTTP tests | 97 passed; 0 failures/errors/skips |
| Existing customer/order/RFM/segmentation PostgreSQL tests | 65 passed |
| New demo/recommendation PostgreSQL scenarios | 3 passed |
| Final total | 165 passed; no skipped tests |
| Demo seed refusal | Existing and already seeded data preserved |
| Seed helper PowerShell syntax | Parsed successfully |
| OpenAPI | Nine path templates parsed; duplicate keys rejected; references resolved |
| Disposable verification cluster | Stopped and removed on success |

The complete test run emitted the existing Mockito Java-agent warning and a non-failing Windows Failsafe closed-pipe warning during fork cleanup after all suites completed. The Maven command exited successfully and all XML test results were checked; no tests were skipped or failures suppressed.

### Actual local packaged-demo verification

The packaged JAR started with the development profile and new project-local PostgreSQL. scripts/seed-demo.ps1 committed six synthetic customers and 16 orders to the previously empty project development tables. At referenceDate=2026-06-30 / PLN / 365 days, the live API returned customerCount=6, eligibleOrderCount=12 and monetary=1435.00. Recommendations contained five planning entries, human review true and automated sending false. CSV contained six data rows and no email/name fields. The JSON/CSV examples are captured responses, not claimed campaign performance.

The application and project database were stopped afterward; the synthetic development dataset is preserved for scripts/run.ps1. The old internship PostgreSQL was not used. At implementation completion, Tasks #05-08 had not been committed/pushed. The developer subsequently explicitly authorized committing and pushing this verified backend completion; no deployment is included.

For review: Why should an inactive audience be checked before selecting activation versus reactivation? Why must a recommendation's KPI name be distinguished from a measured result? How does the atomic seed guard protect existing records? The technical backend slice is complete; the later web panel and next roadmap projects require separate scope.

## Task #09 - First local web panel (2026-12-01, Europe/Istanbul)

The developer requested a modern website after evaluating design skills and MCP options. Scope: a local, read-only MarketFlow analysis panel over the existing Java API, with no deployment, new backend, paid provider or campaign sender. Customer/order editing remains in the API rather than web forms.

- [x] React/TypeScript/Vite workspace under web/, lockfile and scoped ignore rules.
- [x] Overview with full-population segment distribution and per-currency purchase-value chart.
- [x] Customer/order directory with real server pagination.
- [x] Applied reference date/window/currency, server-side segment filtering and actual CSV download.
- [x] Segment-specific recommendations with KPI context, human review and no sending.
- [x] Explicit loading/error/empty states; opt-in, labelled synthetic report snapshot.
- [x] Mobile navigation, local table scrolling, native dialog focus and reduced-motion support.
- [x] Local fonts and CSS/SVG brand artwork, with no third-party photo requests or tracking.
- [x] Setup, scope, business interpretation and Turkish learning notes.
- [ ] Developer learning review (requires discussion, not completed by automation).

| Executed check | Actual result |
|---|---|
| npm run build | TypeScript and Vite production build passed |
| npm test | 4 API-boundary tests passed |
| WEB_LIVE_API=1 npm run test:e2e | 9 Chrome browser tests passed, no skips |
| Live Java scenario | Reports, EUR change, customer/order records, page 2 and CSV verified |
| Desktop/mobile screenshots | Visually inspected; mobile amount overflow corrected and regression assertion passed |
| npm audit | 0 reported vulnerabilities at verification time |
| .\mvnw.cmd -B -ntp test | BUILD SUCCESS; 97 tests, no failures/errors/skips |
| Git ignore checks | node_modules, dist, browser output, .env and local database credentials excluded |
| Java changes | None; existing PostgreSQL integration suite was not rerun for this frontend-only slice |

The first browser-test collection failed because Node required JSON import attributes; imports were corrected and all nine scenarios subsequently passed. The native browser helper reported invalid-directory error 267; existing Chrome through Playwright provided actual browser execution and screenshots. The old internship database was not used, and the development database was not seeded/reset or mutated by this task.

Current scope is a local portfolio prototype, without authentication or public hosting. At implementation completion, no commit/push had been performed for the web slice. The developer subsequently authorized final README preparation and publication; actual publication is represented by Git history and remote main. Developer learning questions and implementation notes: docs/web.md.

After verification the owned Vite/Java processes and project development PostgreSQL were stopped; synthetic data is preserved. Restart with scripts/run.ps1 and npm run dev in web/.


## Project scope closure and web publication - 2026-12-01

The developer explicitly requested keeping this repository as the completed project, updating its README and committing/pushing all appropriate work while excluding private/local data. The agreed technical scope is complete: backend MVP plus the local read-only web panel. Further roadmap projects are separate; developer learning review remains a discussion.

The final README consolidates delivered behavior, both technology stacks, backend/web setup, honest dated verification, synthetic-data interpretation, repository exclusions and local-prototype limitations. No application behavior changed during this publication preparation. Existing successful test reports were reviewed; no new test pass is claimed for documentation edits.

Publish only the reviewed web source/tests/lockfile, ignore rules and documentation to the existing private repository on main without force push. Exclude database/runtime data, generated passwords, real .env files, dependencies, build output and browser artifacts. Synthetic fixtures already committed remain reproducible demonstration inputs, not real customer data. Actual commit/push state is recorded by Git and the remote branch. No application deployment is included.

## Tasks #10–17 — Integrated campaign management (2026-12-02)

Engineering status: implemented and verified for the documented local scope. Learning review: pending developer discussion. The developer explicitly authorized all eight steps together and requested avoiding overengineering/speculative features.

| Task | Delivered acceptance |
|---|---|
| #10 — Scope/model/rules | docs/campaigns.md defines fields, contracts, states, audience interpretation, KPI denominators, roles, limitations and reproducible walkthrough. D021 records same-repository authorization. |
| #11 — Campaign API | V3 migration, UUID entities, DTO validation, create/read/replace-draft APIs, bounded newest-first pagination, shared problem responses and OpenAPI. |
| #12 — Segment audience | Existing SegmentationService reused for current-data preview; activation saves count/time without recipient data or new scoring thresholds. |
| #13 — Lifecycle | DRAFT -> ACTIVE/CANCELLED; ACTIVE -> COMPLETED/CANCELLED; terminal protection, nonempty activation, version checks and real optimistic-lock coverage. |
| #14 — Login/roles | All data APIs require session login; ADMIN read/write, READER read. BCrypt, real CSRF filters, login/logout, expiry feedback and ignored generated local passwords. |
| #15 — Results/KPIs | Atomic manual A/B replacement after completion, count/money/cross-arm guards, exact Java conversion/CAC/ROAS, null denominators and descriptive percentage-point comparison. No statistical winner/causal lift claimed. |
| #16 — Web | Same panel gains Campaigns, draft forms, audience/details, status actions, result input/table, reader controls, error/reload/loading/empty states, accessible scrollable tables and mobile layout. |
| #17 — Verification/demo/docs | Full backend verification, build, frontend boundary tests, isolated packaged-API/Chrome walkthrough, inspected desktop/mobile screenshots and current setup/API/learning documents. |

Executed verification on 2026-12-02:

- `scripts/verify.ps1`: **105 unit/HTTP tests + 74 PostgreSQL integration tests = 179 passed**, zero failures/errors/skips. Fresh V1–V3 migration, constraints, stale versions, actual optimistic locking, frozen details, empty audience, impossible/fractional/null/missing counts, date/money boundaries and existing report/order/customer regressions included. Packaged JAR built successfully.
- `npm run build --prefix web`: TypeScript/Vite production build passed.
- `npm test --prefix web`: **7 passed**, including fresh CSRF per mutation, 204 login/logout, session-expiry events and no automatic retry of rejected writes.
- `scripts/verify-web.ps1`: **13 Chrome tests passed, no skips**, including real login/create/edit/activate/complete/results/reload/logout/reader flow plus original real reports/currencies/records/pagination/CSV. Reader write authorization is also covered by actual security filters. Desktop/mobile screenshots were inspected; campaign panel padding/pagination and session-bar layering were corrected, with viewport/scroll assertions.
- OpenAPI parsed using the already-installed SnakeYAML, duplicate keys rejected and all local references resolved (18 paths). Updated PowerShell scripts parsed. `git diff --check` passed. Local Markdown links and generated-credential/token exclusions were checked without printing credentials.
- Both verification helpers use dedicated disposable project-local databases. Successful clusters are stopped and removed; diagnostic clusters from failed attempts are stopped and ignored. The development database was neither seeded nor reset for these checks. No API/preview process is intentionally left running.

Failures investigated: the first real login test exposed a missing explicit BCrypt PasswordEncoder bean; it was corrected. Strict null-integer rejection changed the earliest invalid-body error from Bean Validation to JSON parsing; the controller test now supplies lookbackDays when checking Bean Validation. One browser assertion expected preserved decimal zeros on a JSON number; it now checks the actual numeric display. Full-page screenshots were taken after scrolling to top with transitions finished; the first images exposed campaign padding/pagination and session-bar overlap, which were repaired and verified. No failed check is represented as a pass.

Only the security starter and its test support were added; versions remain managed by the existing Boot parent. No JWT, broker, separate service, background sender, paid AI, production deployment, automatic commit/push or Marketing Automation work was added. See docs/campaigns.md for the honest manual-result/attribution limitations and Turkish learning questions.

## Campaign stage publication — 2026-12-02

The developer explicitly requested committing/pushing the completed Tasks #10–17 and explaining the application's current behavior. Existing successful verification is 179 backend/PostgreSQL tests, 7 frontend boundary tests and 13 Chrome scenarios; no new test execution is claimed for this publication-only change. Review staged blobs, secret exclusions and whitespace, commit the scoped source/tests/docs, then push to the existing origin/main without force push and verify local/remote HEAD equality. No real customer data, generated credentials, local databases or browser artifacts are included. No deployment is requested.
