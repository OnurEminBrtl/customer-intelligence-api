# Requirements

## Business context and learning

NovaShop is a fictional e-commerce company. Its marketing team needs reliable customer/purchase records before choosing retention actions. Learning allocation: 60% Java/software engineering and 40% marketing/business analytics. Use synthetic data only; synthetic results do not demonstrate real conversion improvements. Customer identity does not imply marketing consent.

## Approved Task #02 - Customers

The developer explicitly approved UUID identity, required stripped firstName/lastName (1-100 characters), required normalized unique email (up to 254 characters), and server-generated UTC createdAt/updatedAt. Email is lowercased with Locale.ROOT, with authoritative case-insensitive database uniqueness.

CRUD uses DTOs and `/api/v1/customers`. POST returns 201/Location, GET/PUT 200, DELETE 204. PUT replaces all editable fields, never identity or creation time. Missing records return 404, duplicate email 409 and invalid input 400. Lists have zero-based page indexes, default size 20, maximum 100 and stable createdAt/id ordering for an unchanged dataset. Unknown fields are rejected. Delete is permanent, except customers referenced by orders cannot be deleted (409).

## Approved Task #03 - Orders

The developer explicitly approved customer-linked UUID orders, positive totalAmount (12 integer digits and 2 fractional digits), explicit PLN/EUR/TRY currency, non-future orderedAt, immutable customer association and the following lifecycle:

- Creation starts at PLACED.
- PLACED may become COMPLETED or CANCELLED.
- COMPLETED may become REFUNDED (full refund status).
- CANCELLED and REFUNDED are terminal; repeating the same state/details is a no-op.

Use BigDecimal and NUMERIC(14,2), with no floating-point arithmetic, silent rounding or currency conversion. Editable purchase details are totalAmount/currency/orderedAt while PLACED. PUT supplies all editable fields and status; completed/cancelled/refunded purchase details are frozen. Order updates use optimistic locking; concurrent stale changes are 409.

CRUD uses `/api/v1/orders`, the same success statuses and problem format as customers. Missing orders/customers are 404, invalid fields are 400, invalid transitions/concurrent writes are 409. Listing supports optional customerId filtering, bounded zero-based pagination, and orderedAt/id ordering. An unknown customer filter yields an empty page. Order deletion is permanent in this synthetic MVP; real retention/audit rules remain a future requirement.

No line items, payment execution, partial refund arithmetic, campaign sending, marketing consent, RFM or segment scoring are introduced by these tasks. REFUNDED is a recorded status; the application does not transfer money.

## Implemented MVP capabilities

| Capability | User and supported decision | Candidate measure |
|---|---|---|
| Raw RFM (Task #04; implemented and verified) | Analyst: compare recency, frequency and monetary value | Reproducibility against fixed reference data |
| VIP/Loyal/New/At Risk/Inactive segments (Task #05 implemented) | Marketer: select retention audiences | Rule coverage, segment counts, no overlaps |
| Segment filtering (Task #06 implemented) | Marketer: inspect a manageable audience | Filter correctness |
| Aggregate segment reports and safe CSV (Task #06 implemented) | Analyst: inspect customer mix and export necessary fields | Accurate aggregates and formula-injection protection |
| Deterministic recommendations (Task #07 implemented) | Marketer: choose an action per segment | Agreement with reviewed segment-to-action rules |

The developer subsequently authorized Task #04 and explicitly approved the narrow raw-RFM contract in docs/rfm.md. It uses a required referenceDate/currency, a default 365-day inclusive UTC window, current COMPLETED orders only, no refund/currency mixing, and all current customers with null/zero metrics when no eligible purchases exist. Task #05 scoring/segment rules were subsequently proposed and explicitly approved in docs/segmentation.md; no thresholds are silently invented.

For business learning, connect STP (segmentation, targeting, positioning), RFM, retention and churn definitions to each feature. Agree on each metric's window and denominator. An order being created is not evidence of a completed purchase, and a completed record is not a measured retention improvement.

## Engineering and operations

Feature-based controller/service/repository/domain/DTO boundaries; constructor injection; explicit transactions and validation. Flyway owns the PostgreSQL schema and Hibernate validates it. UTC Instants use microsecond precision. Errors must not expose rejected customer values or SQL details. OpenAPI is in docs/openapi.yaml. The API is a session-protected localhost prototype, not production-ready; Tasks #10–17 add ADMIN/READER access and CSRF to all data endpoints.

Use only the new project-local PostgreSQL 17.12 installation requested by the developer; never use the old internship-related PostgreSQL 15 or saved connections. Development/test clusters and generated credentials are ignored, password protected and bound to loopback. The application role is not a superuser. Default tests are database-independent; the explicit integration verification uses a fresh isolated PostgreSQL cluster and must not reset development data.

## Later AI evaluation

Before adding an AI feature, document the business problem, deterministic baseline, inputs/outputs, evaluation data, cost, latency, privacy, failure behavior and human approval. Authoritative RFM and financial rules remain deterministic Java/SQL. Validate model outputs and treat retrieved content as untrusted. Do not send private customer data to external models. Paid APIs and new external integrations require approval.

## Approved Tasks #05-06 - Scoring, segments and exports

Implement policy rfm-v1 exactly as documented in docs/segmentation.md. Fixed currency-specific monetary thresholds are learning assumptions, not exchange rates. Use one mutually exclusive segment per customer, with no-eligible-purchase scores null and segment INACTIVE. Apply segment filters before list pagination and report counts.

Expose GET /api/v1/segments, GET /api/v1/reports/segments and GET /api/v1/reports/segments.csv. Lists are paginated and ordered by customer UUID; summary/export cover the full selected population. Summary counts/totals remain separated by requested currency and include all five groups (zero if absent). CSV excludes names/emails, protects delimiters/formula starts, uses UTF-8/CRLF and safe attachment headers, accepts up to 10000 rows, and explicitly rejects larger results without a partial export. Existing current-state RFM semantics remain unchanged. No new persistence or infrastructure is required.

The developer approved proposed rules for other authorized stages and requested avoiding repeated routine confirmations. Preserve explicit communication about consequential scope changes; do not infer authorization to start unrelated future tasks or external paid actions from that preference.

## Completed Tasks #07-08 - Recommendation baseline and portfolio demo

GET /api/v1/recommendations delegates to the full segment summary and returns campaign-v1 planning entries with segment, audienceSize, objective, suggestedAction, primaryKpi and rationale. Requests reuse referenceDate/currency/lookbackDays/segment rules. Unfiltered output has all five entries even if empty; a filter returns only that segment. Responses expose both policy versions, requiresHumanReview=true and automatedSendingEnabled=false. No sender, paid AI call or measured campaign KPI is implemented.

The first backend MVP now includes the synthetic demo fixture and explicit, atomic empty-table-only loader, tested refusal of non-empty/repeated seeds, a reproducible walkthrough, real captured example JSON/CSV, architecture/setup/API/test/limitations documentation and a Turkish learning guide. The six-customer, 16-order fixture yields 12 eligible PLN orders and 1435.00 PLN at referenceDate=2026-06-30. Sample outputs contain only synthetic aggregates and typed IDs. Technical verification does not complete the developer's learning review.

Frontend/web panel, production authentication/authorization and hosting remain separate future scope. Campaign Management System and Marketing Automation Platform are later roadmap projects, not hidden additions to these eight tasks.

## First local web panel - authorized 2026-12-01

Provide a modern read-only MarketFlow panel over existing APIs: overview, paginated customers/orders, RFM segment explorer, full-population charts, recommendation review and CSV. Date/window/currency must be explicit; do not duplicate scoring or aggregation in JavaScript. Distinguish synthetic fixed sample reports from live API responses, and label assumptions and KPI hypotheses. Include responsive layouts, focus/keyboard support and clear loading/empty/error states. Keep the existing Java/PostgreSQL architecture and localhost scope. No web editing forms, campaign execution, authentication, deployment or paid AI is included. See docs/web.md for acceptance and web/README.md for setup.

## Campaign stage — Tasks #10–17

The developer authorized adding this stage to the existing repository on 2026-12-02. The earlier Task #09 scope above is historical; the application now includes campaign editing, local session authentication and roles. The complete campaign contract, targeting interpretation, transitions, validated result input, KPI formulas, authorization and acceptance workflow are in [campaigns.md](campaigns.md). Customer/order editing remains API-only; campaign editing has web forms. No sending, paid AI, external service, deployment or automatic Git publication is included.
