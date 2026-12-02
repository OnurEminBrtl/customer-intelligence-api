# Campaign management — Tasks #10–17

## Scope and architecture

On 2026-12-02 the developer authorized the eight-step campaign stage in the **existing repository**, using narrow, understandable implementations. This supersedes the earlier project-closure decision for this new scope. One Spring Boot application, one PostgreSQL database and the existing React panel remain. No separate service, message broker, JWT infrastructure, rule engine, sender, AI provider or paid dependency is introduced.

The `campaign` feature follows the existing controller/service/repository/domain/DTO boundaries. Flyway V3 adds `campaigns` and `campaign_results`; customer/order schemas and the reviewed `rfm-v1` classification stay intact. Spring Security's managed starter is the only new runtime dependency; its test companion is test-only. Existing Spring Boot dependency management selects compatible versions.

## Contract and business rules

A campaign requires a stripped name (1–120), objective (1–1000), one existing segment, channel EMAIL/SMS/SOCIAL, nonnegative budget (12 integer / 2 fractional digits), PLN/EUR/TRY, planned start/end dates, audience reference date and lookback days (1–3660). End is on/after start, dates are within years 1–9999. Reference dates obey the existing RFM rules (today or earlier in UTC). Budget zero is permitted; budget is not recorded spend. The channel is planning metadata, not a provider connection.

Creation always yields DRAFT and requires version=0. PUT supplies the complete editable definition and its last-read version. IDs/audit fields are server-owned. Only drafts can be edited. A stale client version or concurrent database write returns 409; refresh before retrying. Exact unchanged edits/transitions can be no-ops and keep their version. There is no deletion endpoint: cancel a draft instead.

Manual planning transitions:

- DRAFT -> ACTIVE or CANCELLED.
- ACTIVE -> COMPLETED or CANCELLED.
- COMPLETED and CANCELLED are terminal; same-state requests are idempotent.
- Activation requires a nonempty matching segment. Planned dates do not trigger or prohibit manual transitions. There is no scheduler and ACTIVE does not assert that anything was sent.

`GET /campaigns/{id}/audience` reuses the existing segmentation summary for the campaign's saved date/window/currency/segment. This is a **current-data preview**, not a historical reconstruction. Activation stores only `audienceCountAtActivation` and `activatedAt`. Later customer/order edits can change the preview; they do not rewrite that count. No recipient identities, contact permission, deliveries or consent are recorded. Do not send messages from this count.

List pagination is zero-based, default size 20, maximum 100, ordered createdAt/id descending. Offset pages can move during concurrent edits. Missing campaigns are 404, malformed/invalid inputs 400, invalid state/stale version 409. Unknown fields, numeric enums, fractional integer values and null primitive counts are rejected.

## Manually recorded results

Only COMPLETED campaigns accept results. PUT replaces both A and B arms atomically and requires the campaign's current version. Corrections remain possible after completion and advance that version. GET returns an empty variants list until results have been entered. This is not an event history or production audit log.

Each arm requires exposed people, converting people, newly acquired customers, spend and attributed revenue. Counts are whole numbers 0–1,000,000,000. `newCustomers <= conversions <= exposed`; combined A/B exposures cannot exceed the activation audience. An empty arm must have zero spend/revenue; revenue requires a conversion. Currency is inherited from the campaign, never converted. Spend may exceed the planned budget: the report must preserve actual entered cost rather than silently cap it.

For one-arm recording, submit B with all zeros. Both arms must describe distinct people over the same measurement window. Aggregate entry cannot verify assignment, disjointness, attribution, contact permission or source accuracy. Every response labels results `MANUAL_UNVERIFIED`; use synthetic inputs for this portfolio.

Monetary request inputs accept JSON numbers or decimal strings; web forms preserve their decimal text. Responses use the existing JSON-number contract, with client numbers used only for display. Java BigDecimal computes:

| Field | Definition |
|---|---|
| conversionRatePercent | converting people / exposed people × 100 |
| CAC | recorded spend / newly acquired customers |
| ROAS | attributed revenue / recorded spend |
| conversionRateDifferencePercentagePoints | displayed B conversion rate minus displayed A conversion rate |

Zero denominators yield null, displayed as “—”. Conversion rates/ROAS use 4 decimals; CAC uses 2; rounding is HALF_UP. Counts/money are validated before persistence; PostgreSQL constraints provide another boundary. A higher rate in a tiny manually entered arm does **not** prove lift or a winning treatment. There is no random assignment, confidence interval, significance test, ROI calculation or causal attribution. Shared overhead, taxes, profit/margin and attribution windows are not invented.

## Authentication and authorization

All `/api/v1/**` data endpoints now require a local session, including the previous customer/order/report/CSV endpoints. ADMIN can read and write; READER can read only. `GET /auth/csrf` is public; login/logout use POST with a CSRF token. `/auth/me` returns only username and roles. The application returns JSON 401/403 rather than redirecting API clients to HTML. Passwords, SQL details and rejected customer values are not included in errors.

Use standard Spring Security form authentication, BCrypt and the default server-side session/CSRF lifecycle. JSESSIONID is HttpOnly, SameSite=Strict; sessions idle out after 30 minutes. Login rotates the session ID and CSRF token; logout invalidates the session. The frontend fetches a fresh CSRF token before every write and never retries writes automatically. Browser credentials/tokens are not saved in localStorage/sessionStorage. Vite proxies same-origin `/api`; no permissive CORS rule is added.

Users are a deliberately small, environment-configured local account set: fixed usernames `admin` and `reader`, with `AUTH_ADMIN_PASSWORD` and `AUTH_READER_PASSWORD`. Passwords need 16+ characters and at most 72 UTF-8 bytes. Missing values create no corresponding account; there is no default application password. Passwords are BCrypt-hashed in memory at startup. There is no registration, user database, reset flow, OAuth or token service.

`scripts/run.ps1` generates random local passwords once in **ignored** `.local/development/auth.json`, then passes them to the Java process and restores previous environment values afterward. Existing configured environment passwords take precedence. View that file locally to sign in; never copy it into source, screenshots or documentation. For packaged/manual startup, explicitly configure those environment variables as well as DB settings. `.env.example` is a reference and is not automatically loaded.

This remains a loopback learning application, not a production authentication system. Public hosting would require intentional TLS/secure cookies, account operations, login abuse controls, production configuration and an audit/retention design. HTTP loopback cookies deliberately do not set Secure; do not expose this setup publicly.

Framework references: [Spring Security form login](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/passwords/form.html), [CSRF lifecycle](https://docs.spring.io/spring-security/reference/6.5/servlet/exploits/csrf.html).

## Web flow and synthetic walkthrough

1. From the repository root run `scripts/run.ps1`; in another terminal run `npm ci` then `npm run dev` from `web/`.
2. Open http://127.0.0.1:5173. Sign in as admin using the local password file. Use reader to review without write controls. Sign-out is available in the session bar. Session expiry returns to sign-in.
3. With the separately documented six-customer synthetic fixture, open **Campaigns**, create a draft targeting INACTIVE with reference 2026-06-30 / 365 days / PLN, and save a planned budget of 25.00 and dates 2026-07-01 through 2026-07-07. These are illustrative dates, not a live send schedule.
4. Inspect the current audience preview (2 in that fixture), edit the draft if needed, then mark active and completed. No contact occurs.
5. Enter A: exposed=1, conversions=1, newCustomers=1, spend=5.00, revenue=20.00. Leave B at zero. Save results. Expected A: conversion=100%, CAC=5.00 PLN, ROAS=4; the A/B rate difference is unavailable because B has zero exposure. These are constructed arithmetic examples, not observed business improvements.
6. Reload to confirm persistence, sign out, then sign in as reader. The results remain visible and edit controls are absent; the API also rejects reader writes independently of the UI.

The fixed report snapshot remains an explicit sign-in/error-screen choice; it cannot create or browse campaigns, access live customers/orders or export CSV. Campaign form inputs and metrics are never fabricated when the API fails. Loading, empty, failure/reload, stale-version feedback and disabled pending actions are included. Existing visual language, mobile navigation and native recommendation dialogs are retained.

## Reproducible verification

```powershell
.\scripts\verify.ps1
npm run build --prefix web
npm test --prefix web
.\scripts\verify-web.ps1
```

The first command runs all unit/HTTP tests plus real PostgreSQL scenarios on a fresh dedicated test cluster, applies V1–V3, and builds the JAR. The last command refuses occupied ports 8080/5173, creates a different disposable `novashop_test` database, starts the packaged API with random test accounts, seeds only that disposable database and runs Chrome browser checks. It stops its owned API/database in finally, restores environment values, removes only the verified test directory on success and retains ignored diagnostics on failure. Development data and old internship PostgreSQL are not used.

Browser tests without the helper can run from `web/` with `npm run test:e2e`; the two real-API scenarios are explicitly skipped unless WEB_LIVE_API=1. Prefer the helper rather than manually pointing tests at a development database. Tests never intentionally send email/SMS or use external services.

Actual dated counts and acceptance status are recorded in `docs/tasks.md`; do not infer a passing run from this procedure alone.

## Developer learning review (Turkish)

- Neden bir kampanyanın bütçesi ile gerçekleşen harcaması ayrı alanlar? ROAS neden kârı göstermez?
- Hedef kitle önizlemesi değiştiğinde aktivasyonda kaydedilen sayıyı neden değiştirmiyoruz? Bu sayı neden alıcı listesi veya iletişim izni değildir?
- Oturum çerezi, CSRF koruması ve `version` alanı hangi farklı sorunları çözüyor? Okuyucu düğmelerini gizlemek neden tek başına yetmez?

These questions require developer discussion; technical verification does not complete learning review automatically.
